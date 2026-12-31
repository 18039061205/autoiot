package com.autoiot.openapi.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;

import com.autoiot.cache.DeviceCacheSnapshot;
import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.openapi.mapper.AuDeviceBandwidthMapper;
import com.autoiot.openapi.mapper.AuDeviceMapper;
import com.fasterxml.jackson.databind.ObjectMapper;

class DeviceMessageServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private DeviceLookupService lookupService;
    private WarningService warningService;
    private DeadLetterService deadLetterService;
    private AuDeviceMapper deviceMapper;
    private AuDeviceBandwidthMapper bandwidthMapper;
    private DeviceCacheStore cacheStore;
    private DeviceMessageService service;

    @BeforeEach
    void setUp() {
        lookupService = mock(DeviceLookupService.class);
        warningService = mock(WarningService.class);
        deadLetterService = mock(DeadLetterService.class);
        deviceMapper = mock(AuDeviceMapper.class);
        bandwidthMapper = mock(AuDeviceBandwidthMapper.class);
        cacheStore = mock(DeviceCacheStore.class);
        service = new DeviceMessageService(
                objectMapper,
                lookupService,
                warningService,
                deadLetterService,
                deviceMapper,
                bandwidthMapper,
                cacheStore,
                mock(RedissonClient.class)
        );
    }

    @Test
    void onlineReportsVersionAndOldMessagesPreserveIt() throws Exception {
        var snapshot = device("SN12345678901234", "AA:BB:CC:DD:EE:FF");
        when(lookupService.resolve(snapshot.getDeviceSn())).thenReturn(snapshot);
        var payload = new java.util.HashMap<String, Object>();
        payload.put("sn", snapshot.getDeviceSn()); payload.put("status", "ONLINE");
        payload.put("agentVersion", "1.0.0");
        service.handleStatus(snapshot.getDeviceSn(), objectMapper.writeValueAsString(payload));
        assertEquals("1.0.0", snapshot.getAgentVersion());
        verify(deviceMapper).updateAgentVersion(5L, "1.0.0");
        for (String version : java.util.List.of("bad", "01.0.0", "")) {
            payload.put("agentVersion", version);
            service.handleStatus(snapshot.getDeviceSn(), objectMapper.writeValueAsString(payload));
            assertEquals("1.0.0", snapshot.getAgentVersion());
        }
        payload.remove("agentVersion");
        service.handleStatus(snapshot.getDeviceSn(), objectMapper.writeValueAsString(payload));
        payload.put("status", "OFFLINE");
        service.handleStatus(snapshot.getDeviceSn(), objectMapper.writeValueAsString(payload));
        assertEquals("1.0.0", snapshot.getAgentVersion());
        verify(deviceMapper, org.mockito.Mockito.times(1)).updateAgentVersion(any(), any());
    }

    @Test
    void mismatchRegisterShouldWarnButOnlineAndAck() {
        DeviceCacheSnapshot device = device("SN12345678901234", "AA:BB:CC:DD:EE:FF");
        when(lookupService.resolve(device.getDeviceSn())).thenReturn(device);

        var ack = service.handleRegister(device.getDeviceSn(), """
                {
                  "schemaVersion": 1,
                  "messageId": "register-1",
                  "sn": "SN12345678901234",
                  "mac": "11:22:33:44:55:66",
                  "privateIp": "10.0.0.8"
                }
                """);

        assertTrue(ack.isPresent());
        verify(warningService).record(WarningService.TYPE_SN_MAC_MISMATCH, 5L,
                "SN12345678901234", "11:22:33:44:55:66");
        verify(deviceMapper).markOnline(any(), any(), any());
        verify(cacheStore).cacheDevice(device);
    }

    @Test
    void unknownDeviceShouldWarnAndNotAck() {
        when(lookupService.resolve("UNKNOWN123456789")).thenReturn(null);

        var ack = service.handleRegister("UNKNOWN123456789", """
                {
                  "schemaVersion": 1,
                  "messageId": "register-2",
                  "sn": "UNKNOWN123456789",
                  "mac": "00:11:22:33:44:55",
                  "privateIp": "10.0.0.9"
                }
                """);

        assertFalse(ack.isPresent());
        verify(warningService).record(WarningService.TYPE_UNKNOWN_DEVICE, null,
                "UNKNOWN123456789", "00:11:22:33:44:55");
        verify(deviceMapper, never()).markOnline(any(), any(), any());
    }

    @Test
    void bandwidthWithNonBoundaryCollectTimeShouldGoToDeadLetter() {
        var ack = service.handleBandwidth("SN12345678901234", """
                {
                  "schemaVersion": 1,
                  "messageId": "SN12345678901234:1797771960000",
                  "sn": "SN12345678901234",
                  "mac": "AA:BB:CC:DD:EE:FF",
                  "uploadSpeed": 12.345,
                  "collectTime": "2026-12-21 10:01:00.000",
                  "receiveTime": "2026-12-21 10:01:00.010"
                }
                """);

        assertFalse(ack.isPresent());
        verify(deadLetterService).record(any(), any(), any(), any(), any());
    }

    private DeviceCacheSnapshot device(String sn, String mac) {
        DeviceCacheSnapshot device = new DeviceCacheSnapshot();
        device.setId(5L);
        device.setDeviceSn(sn);
        device.setDeviceMac(mac);
        device.setOnlineStatus(0);
        device.setLastOnlineTime(LocalDateTime.now().minusMinutes(10));
        return device;
    }
}
