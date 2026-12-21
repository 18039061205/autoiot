package com.autoiot.agent;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record AgentConfig(
        String broker,
        String username,
        String password,
        String sn,
        String networkInterface,
        int intervalSeconds,
        Path queuePath,
        int queueMaxRecords,
        long ackRetryMillis
) {

    public static AgentConfig load(Path path) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        }
        AgentConfig config = new AgentConfig(
                required(properties, "mqtt.broker"),
                properties.getProperty("mqtt.username", ""),
                properties.getProperty("mqtt.password", ""),
                required(properties, "device.sn"),
                properties.getProperty("network.interface", "auto"),
                integer(properties, "collect.interval.seconds", 300),
                Path.of(properties.getProperty("queue.path", "/var/lib/autoiot-agent/queue.db")),
                integer(properties, "queue.max-records", 576),
                Long.parseLong(properties.getProperty("ack.retry.millis", "60000"))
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
