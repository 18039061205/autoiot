package com.autoiot.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AgentConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldLoadUnifiedMqttCredentialsAndQueueSettings() throws Exception {
        Path file = tempDir.resolve("agent.properties");
        Files.writeString(file, """
                mqtt.broker=tcp://127.0.0.1:1883
                mqtt.username=shared-user
                mqtt.password=shared-password
                device.sn=SN12345678901234
                network.interface=auto
                queue.path=/tmp/queue.db
                """);

        AgentConfig config = AgentConfig.load(file);

        assertEquals("shared-user", config.username());
        assertEquals("shared-password", config.password());
        assertEquals("SN12345678901234", config.sn());
        assertEquals(576, config.queueMaxRecords());
    }
}
