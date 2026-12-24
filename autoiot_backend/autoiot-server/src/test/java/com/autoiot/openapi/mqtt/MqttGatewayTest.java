package com.autoiot.openapi.mqtt;

import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.mockito.Mockito.mock;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.autoiot.openapi.service.DeviceMessageService;
import com.fasterxml.jackson.databind.ObjectMapper;

class MqttGatewayTest {

    @Test
    void startShouldReturnWhileBrokerIsUnavailable() {
        MqttGateway gateway = new MqttGateway(mock(DeviceMessageService.class), new ObjectMapper());
        ReflectionTestUtils.setField(gateway, "broker", "tcp://127.0.0.1:65535");
        ReflectionTestUtils.setField(gateway, "username", "");
        ReflectionTestUtils.setField(gateway, "password", "");
        ReflectionTestUtils.setField(gateway, "configuredClientId", "test-" + UUID.randomUUID());

        try {
            assertTimeout(Duration.ofSeconds(2), gateway::start);
        } finally {
            gateway.stop();
        }
    }
}
