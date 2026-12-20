package com.autoiot.project.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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
import com.autoiot.project.domain.DeviceSaveDTO;
import com.autoiot.project.entity.AuDevice;
import com.autoiot.project.entity.AuDeviceType;
import com.autoiot.project.mapper.AuDeviceMapper;
import com.autoiot.project.mapper.AuDeviceTypeMapper;
import com.autoiot.project.mapper.AuProjectMapper;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    private AuDeviceMapper deviceMapper;
    @Mock
    private AuDeviceTypeMapper deviceTypeMapper;
    @Mock
    private AuProjectMapper projectMapper;
    @Mock
    private ProjectSupport support;

    @InjectMocks
    private DeviceService deviceService;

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
    }
}
