package com.autoiot.agent;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;

public class AgentRuntime implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(AgentRuntime.class);
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final long MAX_QUEUE = 576;

    private final AgentConfig config;
    private final NetworkMonitor monitor;
    private final PersistentQueue queue;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MqttAgentClient mqttClient;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "agent-scheduler");
        thread.setDaemon(false);
        return thread;
    });
    private final ScheduledExecutorService sender = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "agent-sender");
        thread.setDaemon(false);
        return thread;
    });
    private final ScheduledExecutorService connector = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "agent-connector");
        thread.setDaemon(false);
        return thread;
    });
    private final Object sendMonitor = new Object();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AgentSendPacer sendPacer = new AgentSendPacer();

    private static final long CONNECT_RETRY_MILLIS = 5_000L;
    private LinuxNetworkMonitor.Snapshot baseline;

    public AgentRuntime(AgentConfig config) throws Exception {
        this.config = config;
        this.monitor = config.mock() ? new MockNetworkMonitor(config.mockMac())
                : new LinuxNetworkMonitor(config.networkInterface());
        this.queue = new PersistentQueue(config.queuePath(), config.queueMaxRecords());
        this.baseline = monitor.snapshot();
        this.mqttClient = new MqttAgentClient(config, objectMapper, this::onAck, this::onConnected);
    }

    public void start() throws Exception {
        running.set(true);
        sender.scheduleWithFixedDelay(this::drainOne, 1, 1, TimeUnit.SECONDS);
        connector.execute(this::connectUntilConnected);
        sender.scheduleWithFixedDelay(this::heartbeat, config.heartbeatSeconds(),
                config.heartbeatSeconds(), TimeUnit.SECONDS);
        scheduleNextBoundary();
        log.info("Agent启动完成: sn={}, interface={}, queueLimit={}",
                config.sn(), baseline.interfaceName(), config.queueMaxRecords());
    }

    private void heartbeat() {
        if (!running.get() || !mqttClient.isConnected()) {
            return;
        }
        try {
            mqttClient.publishOnline();
            log.debug("心跳已发布: sn={}", config.sn());
        } catch (Exception e) {
            log.warn("心跳发送失败，等待下一周期");
        }
    }

    private void connectUntilConnected() {
        if (!running.get() || mqttClient.isConnected()) {
            return;
        }
        try {
            mqttClient.connect();
        } catch (Exception e) {
            log.warn("MQTT首次连接失败，{}毫秒后重试: {}", CONNECT_RETRY_MILLIS, e.getMessage());
            if (running.get()) {
                connector.schedule(this::connectUntilConnected, CONNECT_RETRY_MILLIS, TimeUnit.MILLISECONDS);
            }
        }
    }

    private void scheduleNextBoundary() {
        if (!running.get()) {
            return;
        }
        long interval = config.intervalSeconds() * 1000L;
        long now = System.currentTimeMillis();
        long planned = Math.floorDiv(now, interval) * interval + interval;
        scheduler.schedule(() -> collectAndSchedule(planned), planned - now, TimeUnit.MILLISECONDS);
    }

    private void collectAndSchedule(long plannedMillis) {
        try {
            collectAt(plannedMillis);
        } catch (Exception e) {
            log.error("准点采集失败", e);
        } finally {
            scheduleNextBoundary();
        }
    }

    private void collectAt(long plannedMillis) throws Exception {
        LinuxNetworkMonitor.Snapshot current = monitor.snapshot();
        BigDecimal speed = UploadSpeedCalculator.calculate(baseline, current);
        if (!current.valid()) {
            baseline = null;
        } else if (baseline == null) {
            baseline = current;
        } else {
            baseline = current;
        }

        String collectTime = FORMATTER.format(Instant.ofEpochMilli(plannedMillis).atZone(ZONE));
        String receiveTime = FORMATTER.format(Instant.ofEpochMilli(current.timestampMillis()).atZone(ZONE));
        String messageId = config.sn() + ":" + plannedMillis;
        String mac = current.mac() == null ? monitor.mac() : current.mac();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("schemaVersion", 1);
        payload.put("messageId", messageId);
        payload.put("sn", config.sn());
        payload.put("mac", mac);
        payload.put("uploadSpeed", speed);
        payload.put("collectTime", collectTime);
        payload.put("receiveTime", receiveTime);

        String topic = "autoiot/v1/devices/" + config.sn() + "/bandwidth";
        int count = queue.enqueue(messageId, topic, objectMapper.writeValueAsString(payload), collectTime);
        log.info("采集完成: collectTime={}, receiveTime={}, uploadSpeed={} Mbps, queue={}",
                collectTime, receiveTime, speed.toPlainString(), count);
        sender.execute(this::drainOne);
    }

    private void onConnected() {
        sender.execute(() -> {
            try {
                queue.resetSentState();
                mqttClient.publishOnline();
                mqttClient.publishRegister(monitor.mac(), monitor.privateIp());
                log.info("上线与注册已发布: sn={}", config.sn());
                sendPacer.reset();
                drainOne();
            } catch (Exception e) {
                log.error("MQTT连接后注册或恢复发送失败", e);
            }
        });
    }

    private void onAck(String messageId) {
        sender.execute(() -> {
            try {
                if (queue.acknowledge(messageId) && queue.count() == 0) {
                    sendPacer.reset();
                }
                drainOne();
            } catch (Exception e) {
                log.warn("处理服务端ACK失败: {}", e.getMessage());
            }
        });
    }

    private void drainOne() {
        synchronized (sendMonitor) {
            if (!running.get() || !mqttClient.isConnected()) {
                return;
            }
            long now = System.currentTimeMillis();
            int backlog = 0;
            try {
                if (!sendPacer.canSend(now)) {
                    return;
                }
                backlog = queue.count();
                if (backlog == 0) {
                    return;
                }
                PersistentQueue.QueueMessage next = queue.nextSendable(now, config.ackRetryMillis());
                if (next == null) {
                    return;
                }
                mqttClient.publishQueueMessage(next);
                queue.markSent(next.messageId(), now);
                sendPacer.recordSend(now, backlog);
                long interval = AdaptiveSendIntervalPolicy.intervalMillis(backlog);
                log.info("已发送带宽消息: messageId={}, backlog={}, nextInterval={}s",
                        next.messageId(), backlog, interval / 1000);
            } catch (Exception e) {
                if (backlog > 0) {
                    sendPacer.recordSend(now, backlog);
                }
                log.warn("发送队列消息失败，等待下次重试: {}", e.getMessage());
            }
        }
    }

    @Override
    public void close() {
        running.set(false);
        scheduler.shutdownNow();
        sender.shutdownNow();
        connector.shutdownNow();
        mqttClient.close();
        try {
            queue.close();
        } catch (Exception e) {
            log.warn("关闭本地队列异常", e);
        }
    }
}
