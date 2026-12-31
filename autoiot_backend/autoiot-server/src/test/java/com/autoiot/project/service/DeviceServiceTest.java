package com.autoiot.project.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autoiot.common.BusinessException;
import com.autoiot.common.ResultCode;
import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.project.domain.DeviceSaveDTO;
import com.autoiot.project.entity.AuDevice;
import com.autoiot.project.entity.AuDeviceType;
import com.autoiot.project.mapper.AuDeviceMapper;
import com.autoiot.project.mapper.AuDeviceBandwidthMapper;
import com.autoiot.project.mapper.AuDeviceTypeMapper;
import com.autoiot.project.mapper.AuProjectMapper;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    private AuDeviceMapper deviceMapper;
    @Mock
    private AuDeviceBandwidthMapper bandwidthMapper;
    @Mock
    private AuDeviceTypeMapper deviceTypeMapper;
    @Mock
    private AuProjectMapper projectMapper;
    @Mock
    private ProjectSupport support;
    @Mock
    private DeviceCacheStore cacheStore;
    @Mock
    private DeviceCacheSupport cacheSupport;

    @InjectMocks
    private DeviceService deviceService;

    @Test
    void bandwidthUsesShanghaiDayAndRejectsOutsideSevenDays() {
        AuDevice device = new AuDevice();
        device.setId(5L);
        when(deviceMapper.selectById(5L)).thenReturn(device);
        when(support.isAdmin()).thenReturn(true);
        var today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"));
        when(bandwidthMapper.findDay(any(), any(), any())).thenReturn(java.util.List.of());
        assertEquals(java.util.List.of(), deviceService.bandwidth(5L, null));
        verify(bandwidthMapper).findDay(5L, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
        deviceService.bandwidth(5L, today.minusDays(6));
        assertThrows(BusinessException.class, () -> deviceService.bandwidth(5L, today.minusDays(7)));
        assertThrows(BusinessException.class, () -> deviceService.bandwidth(5L, today.plusDays(1)));
    }

    @Test
    void bandwidthRejectsUnboundDeviceForNonAdmin() {
        when(deviceMapper.selectById(5L)).thenReturn(new AuDevice());
        assertThrows(BusinessException.class, () -> deviceService.bandwidth(5L, null));
        verify(bandwidthMapper, never()).findDay(any(), any(), any());
    }

    @Test
    void bandwidthRequiresDeviceProjectAccess() {
        AuDevice device = new AuDevice();
        device.setDeviceProjectId(10L);
        when(deviceMapper.selectById(5L)).thenReturn(device);
        org.mockito.Mockito.doThrow(new BusinessException(ResultCode.FORBIDDEN, "无权访问"))
                .when(support).requireProjectAccess(10L);
        assertThrows(BusinessException.class, () -> deviceService.bandwidth(5L, null));
        verify(bandwidthMapper, never()).findDay(any(), any(), any());
    }

    @Test
    void unboundOptionsShouldRequireAdminOrProjectLeader() {
        when(support.isAdmin()).thenReturn(false);
        when(support.isProjectLeader()).thenReturn(false);

        BusinessException exception = assertThrows(BusinessException.class, () -> deviceService.unboundOptions());

        assertEquals(ResultCode.FORBIDDEN, exception.getCode());
    }

    @Test
    void createShouldNormalizeMacToUppercaseColonFormat() {
        DeviceSaveDTO dto = new DeviceSaveDTO();
        dto.setDeviceTypeId(1L);
        dto.setDeviceMac("aa-bb-cc-dd-ee-ff");
        dto.setDeviceStatus(1);

        AuDeviceType type = new AuDeviceType();
        type.setId(1L);
        type.setDeviceTypeName("传感器");
        when(deviceTypeMapper.selectById(1L)).thenReturn(type);
        when(deviceMapper.selectCount(any())).thenReturn(0L);

        deviceService.create(dto);

        ArgumentCaptor<AuDevice> captor = ArgumentCaptor.forClass(AuDevice.class);
        verify(deviceMapper).insert(captor.capture());
        assertEquals("AA:BB:CC:DD:EE:FF", captor.getValue().getDeviceMac());
        verify(cacheStore).addToBloom(captor.getValue().getDeviceSn());
        verify(cacheSupport).cache(captor.getValue());
    }

    @Test
    void deleteShouldRejectDeviceWithBandwidthHistory() {
        AuDevice device = new AuDevice();
        device.setId(5L);
        device.setDeviceSn("SN_TEST");
        when(deviceMapper.selectById(5L)).thenReturn(device);
        when(bandwidthMapper.countByDeviceId(5L)).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> deviceService.delete(5L));

        assertEquals(ResultCode.DEVICE_HAS_BANDWIDTH, exception.getCode());
        verify(deviceMapper, never()).deleteById(5L);
        verify(cacheStore, never()).removeDevice("SN_TEST");
    }

    @Test
    void deleteShouldRemoveCacheWhenNoBandwidthHistory() {
        AuDevice device = new AuDevice();
        device.setId(5L);
        device.setDeviceSn("SN_TEST");
        when(deviceMapper.selectById(5L)).thenReturn(device);
        when(bandwidthMapper.countByDeviceId(5L)).thenReturn(0L);

        deviceService.delete(5L);

        verify(deviceMapper).deleteById(5L);
        verify(cacheStore).removeDevice("SN_TEST");
    }
}
