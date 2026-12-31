package com.autoiot.project.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autoiot.common.BusinessException;
import com.autoiot.common.ResultCode;
import com.autoiot.project.domain.DeviceTypeVO;
import com.autoiot.project.entity.AuDevice;
import com.autoiot.project.entity.AuDeviceType;
import com.autoiot.project.mapper.AuDeviceMapper;
import com.autoiot.project.mapper.AuDeviceTypeMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeviceTypeService {

    private final AgentVersionService agentVersionService;
    private final AuDeviceTypeMapper deviceTypeMapper;
    private final AuDeviceMapper deviceMapper;
    private final ProjectSupport support;

    public List<DeviceTypeVO> options() {
        return deviceTypeMapper.selectList(new LambdaQueryWrapper<AuDeviceType>()
                        .orderByAsc(AuDeviceType::getDeviceTypeName))
                .stream()
                .map(type -> {
                    DeviceTypeVO vo = new DeviceTypeVO();
                    vo.setId(type.getId());
                    vo.setDeviceTypeName(type.getDeviceTypeName());
                    return vo;
                })
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public void create(String deviceTypeName) {
        support.requireAdmin();
        String name = requireName(deviceTypeName);
        if (existsName(name, null)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "设备类型名称已存在");
        }
        AuDeviceType type = new AuDeviceType();
        type.setDeviceTypeName(name);
        deviceTypeMapper.insert(type);
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, String deviceTypeName) {
        support.requireAdmin();
        AuDeviceType type = deviceTypeMapper.selectById(id);
        if (type == null) {
            throw new BusinessException(ResultCode.DEVICE_TYPE_NOT_FOUND, "设备类型不存在");
        }
        String name = requireName(deviceTypeName);
        if (existsName(name, id)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "设备类型名称已存在");
        }
        type.setDeviceTypeName(name);
        deviceTypeMapper.updateById(type);

        AuDevice update = new AuDevice();
        update.setDeviceTypeName(name);
        deviceMapper.update(update, new LambdaQueryWrapper<AuDevice>()
                .eq(AuDevice::getDeviceTypeId, id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        support.requireAdmin();
        deviceTypeMapper.lockAll();
        agentVersionService.requireTypeUnused(id);
        AuDeviceType type = deviceTypeMapper.selectById(id);
        if (type == null) {
            throw new BusinessException(ResultCode.DEVICE_TYPE_NOT_FOUND, "设备类型不存在");
        }
        Long count = deviceMapper.selectCount(new LambdaQueryWrapper<AuDevice>()
                .eq(AuDevice::getDeviceTypeId, id));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.DEVICE_TYPE_IN_USE, "设备类型已被使用，禁止删除");
        }
        deviceTypeMapper.deleteById(id);
    }

    public AuDeviceType findById(Long id) {
        if (id == null) {
            return null;
        }
        return deviceTypeMapper.selectById(id);
    }

    private String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "设备类型名称不能为空");
        }
        return name.trim();
    }

    private boolean existsName(String name, Long excludeId) {
        Long count = deviceTypeMapper.selectCount(new LambdaQueryWrapper<AuDeviceType>()
                .eq(AuDeviceType::getDeviceTypeName, name)
                .ne(excludeId != null, AuDeviceType::getId, excludeId));
        return count != null && count > 0;
    }
}
