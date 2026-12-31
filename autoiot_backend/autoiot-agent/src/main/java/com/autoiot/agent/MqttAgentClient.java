package com.autoiot.agent;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class MqttAgentClient implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(MqttAgentClient.class);

    private final AgentConfig config;
    private final ObjectMapper objectMapper;
    private final Consumer<String> ackConsumer;
    private final Runnable connectedListener;
    private final MqttClient client;

    public MqttAgentClient(
            AgentConfig config,
            ObjectMapper objectMapper,
            Consumer<String> ackConsumer,
            Runnable connectedListener
    ) throws Exception {
        this.config = config;
        this.objectMapper = objectMapper;
        this.ackConsumer = ackConsumer;
        this.connectedListener = connectedListener;
        this.client = new MqttClient(config.broker(), "autoiot-agent-" + config.sn(), new MemoryPersistence());
        this.client.setCallback(new Callback());
    }

    public void connect() throws Exception {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(60);
        if (!config.username().isBlank()) {
            options.setUserName(config.username());
            options.setPassword(config.password().toCharArray());
        }
        Map<String, Object> offline = new LinkedHashMap<>();
        offline.put("sn", config.sn());
        offline.put("status", "OFFLINE");
        options.setWill(
                topic("status"),
                objectMapper.writeValueAsBytes(offline),
                1,
                false
        );
        client.connect(options);
    }

    public boolean isConnected() {
        return client.isConnected();
    }

    public void publishRegister(String mac, String privateIp) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("schemaVersion", 1);
        payload.put("messageId", "register:" + config.sn() + ":" + System.currentTimeMillis());
        payload.put("sn", config.sn());
        payload.put("mac", mac);
        payload.put("privateIp", privateIp);
        publish(topic("register"), payload);
    }

    public void publishQueueMessage(PersistentQueue.QueueMessage message) throws Exception {
        MqttMessage mqttMessage = new MqttMessage(message.payload().getBytes(StandardCharsets.UTF_8));
        mqttMessage.setQos(1);
        mqttMessage.setRetained(false);
        client.publish(message.topic(), mqttMessage);
    }

    public void publishOnline() throws Exception {
        Map<String, Object> online = new LinkedHashMap<>();
        online.put("sn", config.sn());
        online.put("status", "ONLINE");
        online.put("agentVersion", AgentVersion.AGENT_VERSION);
        publish(topic("status"), online);
    }

    public void publishOffline() throws Exception {
        Map<String, Object> offline = new LinkedHashMap<>();
        offline.put("sn", config.sn());
        offline.put("status", "OFFLINE");
        publish(topic("status"), offline);
    }

    private void publish(String topic, Object payload) throws Exception {
        MqttMessage message = new MqttMessage(objectMapper.writeValueAsBytes(payload));
        message.setQos(1);
        message.setRetained(false);
        client.publish(topic, message);
    }

    private String topic(String suffix) {
        return "autoiot/v1/devices/" + config.sn() + "/" + suffix;
    }

    @Override
    public void close() {
        try {
            if (client.isConnected()) {
                publishOffline();
                client.disconnect(1000);
            }
            client.close();
        } catch (Exception e) {
            log.warn("关闭MQTT客户端异常", e);
        }
    }

    private class Callback implements MqttCallbackExtended {

        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
            try {
                client.subscribe(topic("ack"), 1);
                connectedListener.run();
            } catch (Exception e) {
                log.error("MQTT连接完成后处理失败", e);
            }
        }

        @Override
        public void connectionLost(Throwable cause) {
            log.warn("MQTT连接断开，等待自动重连: {}", cause == null ? "unknown" : cause.getMessage());
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            try {
                JsonNode node = objectMapper.readTree(message.getPayload());
                String messageId = node.path("messageId").asText("");
                boolean success = node.path("success").asBoolean(false);
                if (success && !messageId.isBlank()) {
                    ackConsumer.accept(messageId);
                }
            } catch (Exception e) {
                log.warn("解析服务端ACK失败: {}", e.getMessage());
            }
        }

        @Override
        public void deliveryComplete(IMqttDeliveryToken token) {
            // 带宽消息还需等待服务端应用ACK，PUBACK不删除本地队列。
        }
    }
}
