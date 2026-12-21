package com.autoiot.openapi.mqtt;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.autoiot.openapi.domain.AckMessage;
import com.autoiot.openapi.service.DeviceMessageService;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MqttGateway {

    private static final Logger log = LoggerFactory.getLogger(MqttGateway.class);
    private static final String DEVICE_TOPIC_PREFIX = "autoiot/v1/devices/";
    private static final String SHARED_GROUP = "$share/autoiot-openapi/";
    private static final long CONNECT_RETRY_MILLIS = 5_000L;

    private final DeviceMessageService messageService;
    private final ObjectMapper objectMapper;

    @Value("${autoiot.mqtt.broker}")
    private String broker;
    @Value("${autoiot.mqtt.username:}")
    private String username;
    @Value("${autoiot.mqtt.password:}")
    private String password;
    @Value("${autoiot.mqtt.client-id:}")
    private String configuredClientId;

    private final ScheduledExecutorService connector = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "openapi-mqtt-connector");
        thread.setDaemon(true);
        return thread;
    });
    private volatile boolean running;
    private final AtomicBoolean subscribed = new AtomicBoolean(false);
    private MqttClient client;
    private MqttConnectOptions options;

    @PostConstruct
    public void start() throws Exception {
        String clientId = configuredClientId == null || configuredClientId.isBlank()
                ? "autoiot-openapi-" + UUID.randomUUID().toString().substring(0, 8)
                : configuredClientId;
        client = new MqttClient(broker, clientId, new MemoryPersistence());
        client.setCallback(new Callback());
        options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(60);
        if (username != null && !username.isBlank()) {
            options.setUserName(username);
            options.setPassword(password == null ? new char[0] : password.toCharArray());
        }
        running = true;
        connector.execute(this::connectUntilConnected);
    }

    private void connectUntilConnected() {
        if (!running || client == null) {
            return;
        }
        if (client.isConnected()) {
            ensureSubscribed();
            return;
        }
        try {
            client.connect(options);
            ensureSubscribed();
            log.info("OpenAPI MQTT 已连接: broker={}", broker);
        } catch (Exception e) {
            log.warn("OpenAPI MQTT连接失败，{}毫秒后重试: {}", CONNECT_RETRY_MILLIS, e.getMessage());
            scheduleRetry(this::connectUntilConnected);
        }
    }

    private void ensureSubscribed() {
        if (!running || client == null || !client.isConnected()) {
            return;
        }
        if (!subscribed.compareAndSet(false, true)) {
            return;
        }
        try {
            subscribe();
        } catch (Exception e) {
            subscribed.set(false);
            log.error("OpenAPI MQTT订阅失败，将重试", e);
            scheduleRetry(this::ensureSubscribed);
        }
    }

    private void scheduleRetry(Runnable task) {
        if (running) {
            connector.schedule(task, CONNECT_RETRY_MILLIS, TimeUnit.MILLISECONDS);
        }
    }

    @PreDestroy
    public void stop() {
        running = false;
        subscribed.set(false);
        connector.shutdownNow();
        try {
            if (client != null && client.isConnected()) {
                client.disconnect(1000);
            }
            if (client != null) {
                client.close();
            }
        } catch (Exception e) {
            log.warn("关闭MQTT客户端异常", e);
        }
    }

    private synchronized void subscribe() throws Exception {
        String[] topics = {
                SHARED_GROUP + DEVICE_TOPIC_PREFIX + "+/register",
                SHARED_GROUP + DEVICE_TOPIC_PREFIX + "+/bandwidth",
                SHARED_GROUP + DEVICE_TOPIC_PREFIX + "+/status"
        };
        int[] qos = {1, 1, 1};
        client.subscribe(topics, qos);
        log.info("OpenAPI MQTT 共享订阅完成: {}", String.join(", ", topics));
    }

    private void handleMessage(String topic, MqttMessage mqttMessage) {
        String payload = new String(mqttMessage.getPayload(), StandardCharsets.UTF_8);
        String sn = extractSn(topic);
        if (sn == null) {
            log.warn("忽略无法解析SN的MQTT Topic: {}", topic);
            return;
        }
        try {
            Optional<AckMessage> ack = Optional.empty();
            if (topic.endsWith("/register")) {
                ack = messageService.handleRegister(sn, payload);
            } else if (topic.endsWith("/bandwidth")) {
                ack = messageService.handleBandwidth(sn, payload);
            } else if (topic.endsWith("/status")) {
                messageService.handleStatus(sn, payload);
            }
            if (ack.isPresent()) {
                publishAck(sn, ack.get());
            }
        } catch (Exception e) {
            log.error("处理MQTT消息失败，Topic={}，消息将不发送应用ACK", topic, e);
        }
    }

    private void publishAck(String sn, AckMessage ack) throws Exception {
        MqttMessage response = new MqttMessage(objectMapper.writeValueAsBytes(ack));
        response.setQos(1);
        response.setRetained(false);
        client.publish(DEVICE_TOPIC_PREFIX + sn + "/ack", response);
    }

    private String extractSn(String topic) {
        if (!topic.startsWith(DEVICE_TOPIC_PREFIX)) {
            return null;
        }
        String remaining = topic.substring(DEVICE_TOPIC_PREFIX.length());
        int slash = remaining.indexOf('/');
        if (slash <= 0) {
            return null;
        }
        return remaining.substring(0, slash);
    }

    private class Callback implements MqttCallbackExtended {

        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
            subscribed.set(false);
            connector.execute(MqttGateway.this::ensureSubscribed);
        }

        @Override
        public void connectionLost(Throwable cause) {
            subscribed.set(false);
            log.warn("OpenAPI MQTT 连接断开，将自动重连: {}", cause == null ? "unknown" : cause.getMessage());
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            handleMessage(topic, message);
        }

        @Override
        public void deliveryComplete(IMqttDeliveryToken token) {
            // 发布ACK后的回调，不需要额外处理。
        }
    }
}
