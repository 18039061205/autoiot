package com.autoiot.openapi.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
import org.springframework.test.util.ReflectionTestUtils;

import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.openapi.entity.AuDevice;
import com.autoiot.openapi.mapper.AuDeviceBandwidthMapper;
import com.autoiot.openapi.mapper.AuDeviceMapper;

class DeviceMaintenanceSchedulerTest {

    private AuDeviceMapper deviceMapper;
    private DeviceCacheStore cacheStore;
    private DeviceMaintenanceScheduler scheduler;

    @Test
    void defaultsToTwoMinuteTimeoutAndThirtySecondScan() throws Exception {
        var type = DeviceMaintenanceScheduler.class;
        var timeout = type.getDeclaredField("offlineTimeoutMinutes")
                .getAnnotation(org.springframework.beans.factory.annotation.Value.class);
        var scan = type.getDeclaredMethod("markTimeoutDevicesOffline")
                .getAnnotation(org.springframework.scheduling.annotation.Scheduled.class);
        org.junit.jupiter.api.Assertions.assertEquals("${autoiot.device-online.timeout-minutes:2}", timeout.value());
        org.junit.jupiter.api.Assertions.assertEquals("${autoiot.device-online.check-interval-ms:30000}", scan.fixedDelayString());
    }

    @BeforeEach
    void setUp() {
        deviceMapper = mock(AuDeviceMapper.class);
        cacheStore = mock(DeviceCacheStore.class);
        scheduler = new DeviceMaintenanceScheduler(
                deviceMapper,
                mock(AuDeviceBandwidthMapper.class),
                cacheStore,
                mock(RedissonClient.class)
        );
        ReflectionTestUtils.setField(scheduler, "offlineTimeoutMinutes", 2L);
    }

    @Test
    void shouldNotRemoveCacheWhenDeviceBecameFreshDuringScan() {
        AuDevice device = onlineDevice();
        when(deviceMapper.selectList(any())).thenReturn(List.of(device));
        when(deviceMapper.markOfflineIfStale(anyLong(), any(), any())).thenReturn(0);

        scheduler.markTimeoutDevicesOffline();

        verify(deviceMapper).markOfflineIfStale(anyLong(), any(), any());
        verify(cacheStore, never()).removeDevice(device.getDeviceSn());
    }

    @Test
    void shouldRemoveCacheOnlyAfterConditionalOfflineUpdateSucceeds() {
        AuDevice device = onlineDevice();
        when(deviceMapper.selectList(any())).thenReturn(List.of(device));
        when(deviceMapper.markOfflineIfStale(anyLong(), any(), any())).thenReturn(1);

        scheduler.markTimeoutDevicesOffline();

        verify(cacheStore).removeDevice(device.getDeviceSn());
    }

    private AuDevice onlineDevice() {
        AuDevice device = new AuDevice();
        device.setId(5L);
        device.setDeviceSn("SN12345678901234");
        device.setOnlineStatus(1);
        return device;
    }
}
