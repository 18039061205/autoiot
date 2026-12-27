package com.autoiot.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AgentConfigTest {

    @TempDir
    Path tempDir;

    private AgentConfig load(String extra) throws Exception {
        Path file = tempDir.resolve("mock.properties");
        Files.writeString(file, "mqtt.broker=tcp://localhost:1883\ndevice.sn=SN12345678901234\n" + extra);
        return AgentConfig.load(file);
    }

    @Test
    void realDeviceAlsoSendsHeartbeatsBeforeTimeout() throws Exception {
        assertEquals(30, load("").heartbeatSeconds());
        assertEquals(45, load("heartbeat.interval.seconds=45").heartbeatSeconds());
        assertThrows(IllegalArgumentException.class, () -> load("heartbeat.interval.seconds=120"));
    }

    @Test
    void rejectsUnsafeMockConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> load("agent.mode=typo"));
        assertThrows(IllegalArgumentException.class, () -> load("agent.mode=mock"));
        String mock = "agent.mode=mock\ndevice.mac=02-aa-bb-cc-dd-ee\n";
        for (String invalid : new String[]{"device.mac=bad", "device.sn=../#", "heartbeat.interval.seconds=0",
                "heartbeat.interval.seconds=120"}) {
            assertThrows(IllegalArgumentException.class, () -> load(mock + invalid));
        }
    }

    @Test
    void isolatesMockQueues() throws Exception {
        String mock = "agent.mode=mock\ndevice.mac=02-aa-bb-cc-dd-ee\n";
        Path queue = load(mock).queuePath();
        assertNotEquals(load("").queuePath(), queue);
        assertNotEquals(load(mock + "device.sn=SN12345678901235").queuePath(), queue);
        assertNotEquals(load(mock + "mqtt.broker=tcp://localhost:1884").queuePath(), queue);
    }

    @Test
    void simulatesUploadWithoutLinuxFiles() throws Exception {
        AgentConfig config = load("agent.mode=mock\ndevice.mac=02-aa-bb-cc-dd-ee");
        assertTrue(config.mock());
        assertEquals(30, config.heartbeatSeconds());
        MockNetworkMonitor monitor = new MockNetworkMonitor(config.mockMac());
        var before = monitor.snapshot();
        var after = monitor.sample(before.timestampMillis() + 300_000);
        assertEquals("02:AA:BB:CC:DD:EE", after.mac());
        double speed = UploadSpeedCalculator.calculate(before, after).doubleValue();
        assertTrue(speed >= 1 && speed <= 100);
    }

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
        assertFalse(config.mock());

        assertEquals("shared-user", config.username());
        assertEquals("shared-password", config.password());
        assertEquals("SN12345678901234", config.sn());
        assertEquals(576, config.queueMaxRecords());
    }
}
