package com.autoiot.agent;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

public record AgentConfig(
        String broker,
        String username,
        String password,
        String sn,
        String networkInterface,
        int intervalSeconds,
        Path queuePath,
        int queueMaxRecords,
        long ackRetryMillis,
        String mockMac,
        int heartbeatSeconds
) {

    public boolean mock() {
        return mockMac != null;
    }

    public static AgentConfig load(Path path) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        }
        String broker = required(properties, "mqtt.broker");
        String sn = required(properties, "device.sn");
        String mode = properties.getProperty("agent.mode", "linux").trim();
        String mac = null;
        int heartbeat = integer(properties, "heartbeat.interval.seconds", 30);
        if (heartbeat < 1 || heartbeat >= 120) {
            throw new IllegalArgumentException("心跳周期应为 1 至 119 秒");
        }
        Path queue = Path.of("/var/lib/autoiot-agent/queue.db");
        if ("mock".equals(mode)) {
            if (!sn.matches("SN[0-9]{14}")) {
                throw new IllegalArgumentException("模拟设备 SN 应为 SN 加 14 位数字");
            }
            mac = required(properties, "device.mac").replace('-', ':').toUpperCase(java.util.Locale.ROOT);
            if (!mac.matches("([0-9A-F]{2}:){5}[0-9A-F]{2}")) {
                throw new IllegalArgumentException("device.mac 格式错误");
            }
            UUID namespace = UUID.nameUUIDFromBytes((broker + "|" + mac).getBytes(StandardCharsets.UTF_8));
            queue = Path.of(System.getProperty("user.home"), ".autoiot-agent", "mock",
                    namespace.toString(), sn + ".db");
        } else if (!"linux".equals(mode)) {
            throw new IllegalArgumentException("agent.mode 仅支持 linux 或 mock");
        }
        AgentConfig config = new AgentConfig(
                broker,
                properties.getProperty("mqtt.username", ""),
                properties.getProperty("mqtt.password", ""),
                sn,
                properties.getProperty("network.interface", "auto"),
                integer(properties, "collect.interval.seconds", 300),
                Path.of(properties.getProperty("queue.path", queue.toString())),
                integer(properties, "queue.max-records", 576),
                Long.parseLong(properties.getProperty("ack.retry.millis", "60000")),
                mac, heartbeat
        );
        if (config.intervalSeconds() != 300) {
            throw new IllegalArgumentException("当前版本只支持 300 秒准点采集周期");
        }
        if (config.queueMaxRecords() != 576) {
            throw new IllegalArgumentException("当前版本队列上限固定为 576 条");
        }
        return config;
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("缺少配置项: " + key);
        }
        return value.trim();
    }

    private static int integer(Properties properties, String key, int defaultValue) {
        return Integer.parseInt(properties.getProperty(key, String.valueOf(defaultValue)).trim());
    }
}
