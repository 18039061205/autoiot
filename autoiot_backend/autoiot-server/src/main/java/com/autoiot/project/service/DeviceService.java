package com.autoiot.project.service;

import java.security.SecureRandom;
import java.util.Collections;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.common.BusinessException;
import com.autoiot.common.PageBounds;
import com.autoiot.common.ResultCode;
import com.autoiot.project.domain.DeviceBindDTO;
import com.autoiot.project.domain.DeviceOptionVO;
import com.autoiot.project.domain.DeviceQueryDTO;
import com.autoiot.project.domain.DeviceSaveDTO;
import com.autoiot.project.domain.DeviceStatusDTO;
import com.autoiot.project.domain.DeviceUpdateDTO;
import com.autoiot.project.domain.DeviceVO;
import com.autoiot.project.entity.AuDevice;
import com.autoiot.project.entity.AuDeviceType;
import com.autoiot.project.entity.AuProject;
import com.autoiot.project.mapper.AuDeviceMapper;
import com.autoiot.project.mapper.AuDeviceBandwidthMapper;
import com.autoiot.project.mapper.AuDeviceTypeMapper;
import com.autoiot.project.mapper.AuProjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private static final String DEVICE_STATUS = "device_status";
    private static final String MAC_PATTERN = "^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuDeviceMapper deviceMapper;
    private final AuDeviceBandwidthMapper bandwidthMapper;
    private final AuDeviceTypeMapper deviceTypeMapper;
    private final AuProjectMapper projectMapper;
    private final ProjectSupport support;
    private final DeviceCacheStore cacheStore;
    private final DeviceCacheSupport cacheSupport;

    public IPage<DeviceVO> page(DeviceQueryDTO query) {
        int pageNum = PageBounds.pageNum(query.getPageNum());
        int pageSize = PageBounds.pageSize(query.getPageSize());

        if (!support.isAdmin()) {
            if (query.getProjectId() == null) {
                return new Page<>(pageNum, pageSize);
            }
            support.requireProjectAccess(query.getProjectId());
        }

        LambdaQueryWrapper<AuDevice> wrapper = new LambdaQueryWrapper<AuDevice>()
                .like(hasText(query.getDeviceSn()), AuDevice::getDeviceSn, query.getDeviceSn())
                .eq(query.getDeviceStatus() != null, AuDevice::getDeviceStatus, query.getDeviceStatus())
                .eq(query.getDeviceTypeId() != null, AuDevice::getDeviceTypeId, query.getDeviceTypeId())
                .eq(query.getProjectId() != null, AuDevice::getDeviceProjectId, query.getProjectId())
                .orderByDesc(AuDevice::getCreatedTime);

        IPage<AuDevice> source = deviceMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        Page<DeviceVO> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(source.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    public List<com.autoiot.project.domain.DeviceBandwidthVO> bandwidth(Long id, java.time.LocalDate date) {
        detail(id);
        java.time.LocalDate today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"));
        java.time.LocalDate day = date == null ? today : date;
        if (day.isBefore(today.minusDays(6)) || day.isAfter(today)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "仅支持查询最近七天的单日带宽");
        }
        return bandwidthMapper.findDay(id, day.atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    public DeviceVO detail(Long id) {
        AuDevice device = findDevice(id);
        if (device.getDeviceProjectId() != null) {
            support.requireProjectAccess(device.getDeviceProjectId());
        } else if (!support.isAdmin()) {
            throw new BusinessException(ResultCode.DEVICE_OUT_OF_SCOPE, "无权查看该设备");
        }
        return toVO(device);
    }

    @Transactional(rollbackFor = Exception.class)
    public void create(DeviceSaveDTO dto) {
        support.requireAdmin();
        AuDeviceType type = findType(dto.getDeviceTypeId());
        support.validateDictCode(DEVICE_STATUS, dto.getDeviceStatus(), "设备状态无效");
        String mac = requireMac(dto.getDeviceMac());
        if (existsMac(mac, null)) {
            throw new BusinessException(ResultCode.DEVICE_MAC_EXISTS, "MAC地址已存在");
        }
        AuProject project = findProject(dto.getDeviceProjectId());

        AuDevice device = new AuDevice();
        device.setDeviceTypeId(type.getId());
        device.setDeviceTypeName(type.getDeviceTypeName());
        device.setDeviceSn(generateSn());
        device.setDeviceMac(mac);
        device.setDeviceStatus(dto.getDeviceStatus());
        if (project != null) {
            device.setDeviceProjectId(project.getId());
            device.setDeviceProjectName(project.getProjectName());
        }
        device.setProjectRemark(validateRemark(dto.getProjectRemark()));
        device.setOnlineStatus(0);
        cacheStore.addToBloom(device.getDeviceSn());
        try {
            deviceMapper.insert(device);
        } catch (DuplicateKeyException e) {
            if (existsMac(mac, null)) {
                throw new BusinessException(ResultCode.DEVICE_MAC_EXISTS, "MAC地址已存在");
            }
            throw new BusinessException(ResultCode.DEVICE_SN_GENERATE_FAILED, "设备SN生成冲突，请重试");
        }
        cacheSupport.cache(device);
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DeviceUpdateDTO dto) {
        AuDevice device = findDevice(id);
        if (!support.isAdmin()) {
            if (device.getDeviceProjectId() == null) {
                throw new BusinessException(ResultCode.DEVICE_OUT_OF_SCOPE, "设备未分配项目");
            }
            support.requireProjectLeader(device.getDeviceProjectId());
            // 备注允许清空：updateById 会忽略 null 字段，必须用 wrapper 显式 set
            deviceMapper.update(new AuDevice(), new LambdaUpdateWrapper<AuDevice>()
                    .eq(AuDevice::getId, id)
                    .set(AuDevice::getProjectRemark, validateRemark(dto.getProjectRemark())));
            cacheSupport.cache(findDevice(id));
            return;
        }

        if (dto.getDeviceTypeId() == null || dto.getDeviceStatus() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "设备类型和设备状态不能为空");
        }
        AuDeviceType type = findType(dto.getDeviceTypeId());
        support.validateDictCode(DEVICE_STATUS, dto.getDeviceStatus(), "设备状态无效");
        AuProject project = findProject(dto.getDeviceProjectId());

        device.setDeviceTypeId(type.getId());
        device.setDeviceTypeName(type.getDeviceTypeName());
        device.setDeviceStatus(dto.getDeviceStatus());
        device.setDeviceProjectId(project == null ? null : project.getId());
        device.setDeviceProjectName(project == null ? null : project.getProjectName());
        device.setProjectRemark(validateRemark(dto.getProjectRemark()));
        if (project == null) {
            // 编辑时选择"不部署"等价于解绑，需要显式把归属字段置空并清空备注
            deviceMapper.update(device, new LambdaUpdateWrapper<AuDevice>()
                    .eq(AuDevice::getId, id)
                    .set(AuDevice::getDeviceProjectId, null)
                    .set(AuDevice::getDeviceProjectName, null)
                    .set(AuDevice::getProjectRemark, null));
        } else {
            deviceMapper.updateById(device);
        }
        cacheSupport.cache(findDevice(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        support.requireAdmin();
        AuDevice device = findDevice(id);
        if (bandwidthMapper.countByDeviceId(id) > 0) {
            throw new BusinessException(ResultCode.DEVICE_HAS_BANDWIDTH, "设备存在历史带宽记录，只能修改为弃用状态");
        }
        deviceMapper.deleteById(id);
        cacheStore.removeDevice(device.getDeviceSn());
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, DeviceStatusDTO dto) {
        AuDevice device = findDevice(id);
        requireDeviceManager(device);
        support.validateDictCode(DEVICE_STATUS, dto.getDeviceStatus(), "设备状态无效");
        AuDevice update = new AuDevice();
        update.setId(id);
        update.setDeviceStatus(dto.getDeviceStatus());
        deviceMapper.updateById(update);
        cacheSupport.cache(findDevice(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void bind(Long id, DeviceBindDTO dto) {
        AuDevice device = findDevice(id);
        if (dto.getProjectId() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "项目ID不能为空");
        }
        support.requireProjectLeader(dto.getProjectId());
        if (!support.isAdmin() && device.getDeviceProjectId() != null
                && !dto.getProjectId().equals(device.getDeviceProjectId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能绑定未分配或本项目设备");
        }
        AuProject project = projectMapper.selectById(dto.getProjectId());
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND, "项目不存在");
        }
        AuDevice update = new AuDevice();
        update.setId(id);
        update.setDeviceProjectId(project.getId());
        update.setDeviceProjectName(project.getProjectName());
        deviceMapper.updateById(update);
        cacheSupport.cache(findDevice(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void unbind(Long id) {
        AuDevice device = findDevice(id);
        requireDeviceManager(device);
        // 解绑字段全部为 null，updateById 不会生成 SET，必须用 wrapper 显式置空
        deviceMapper.update(new AuDevice(), new LambdaUpdateWrapper<AuDevice>()
                .eq(AuDevice::getId, id)
                .set(AuDevice::getDeviceProjectId, null)
                .set(AuDevice::getDeviceProjectName, null)
                .set(AuDevice::getProjectRemark, null));
        cacheSupport.cache(findDevice(id));
    }

    public List<DeviceOptionVO> unboundOptions() {
        if (!support.isAdmin() && !support.isProjectLeader()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅管理员或项目负责人可查询未分配设备");
        }
        return deviceMapper.selectList(new LambdaQueryWrapper<AuDevice>()
                        .isNull(AuDevice::getDeviceProjectId)
                        .orderByAsc(AuDevice::getDeviceSn)
                        .last("limit " + PageBounds.MAX_PAGE_SIZE))
                .stream()
                .map(device -> {
                    DeviceOptionVO vo = new DeviceOptionVO();
                    vo.setId(device.getId());
                    vo.setDeviceSn(device.getDeviceSn());
                    vo.setDeviceMac(device.getDeviceMac());
                    return vo;
                })
                .toList();
    }

    private void requireDeviceManager(AuDevice device) {
        if (support.isAdmin()) {
            return;
        }
        if (device.getDeviceProjectId() == null) {
            throw new BusinessException(ResultCode.DEVICE_OUT_OF_SCOPE, "设备未分配项目");
        }
        support.requireProjectLeader(device.getDeviceProjectId());
    }

    private AuDevice findDevice(Long id) {
        AuDevice device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "设备不存在");
        }
        return device;
    }

    private AuDeviceType findType(Long typeId) {
        AuDeviceType type = deviceTypeMapper.selectById(typeId);
        if (type == null) {
            throw new BusinessException(ResultCode.DEVICE_TYPE_NOT_FOUND, "设备类型不存在");
        }
        return type;
    }

    private AuProject findProject(Long projectId) {
        if (projectId == null) {
            return null;
        }
        AuProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND, "项目不存在");
        }
        return project;
    }

    private String generateSn() {
        for (int i = 0; i < 10; i++) {
            String random = String.format("%04d", RANDOM.nextInt(10000));
            String sn = "SN" + (System.currentTimeMillis() / 1000) + random;
            Long count = deviceMapper.selectCount(new LambdaQueryWrapper<AuDevice>()
                    .eq(AuDevice::getDeviceSn, sn));
            if (count == null || count == 0) {
                return sn;
            }
        }
        throw new BusinessException(ResultCode.DEVICE_SN_GENERATE_FAILED, "设备SN生成失败，请重试");
    }

    private String requireMac(String mac) {
        if (mac == null || !mac.matches(MAC_PATTERN)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "MAC地址格式不正确");
        }
        return mac.trim().replace('-', ':').toUpperCase();
    }

    private boolean existsMac(String mac, Long excludeId) {
        Long count = deviceMapper.selectCount(new LambdaQueryWrapper<AuDevice>()
                .eq(AuDevice::getDeviceMac, mac)
                .ne(excludeId != null, AuDevice::getId, excludeId));
        return count != null && count > 0;
    }

    private String validateRemark(String remark) {
        if (remark == null) {
            return null;
        }
        String value = remark.trim();
        if (value.length() > 200) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "设备项目备注最多200字");
        }
        return value.isEmpty() ? null : value;
    }

    private DeviceVO toVO(AuDevice device) {
        DeviceVO vo = new DeviceVO();
        vo.setId(device.getId());
        vo.setDeviceTypeId(device.getDeviceTypeId());
        vo.setDeviceTypeName(device.getDeviceTypeName());
        vo.setDeviceSn(device.getDeviceSn());
        vo.setDeviceMac(device.getDeviceMac());
        vo.setDeviceStatus(device.getDeviceStatus());
        vo.setDeviceStatusName(support.dictName(DEVICE_STATUS, device.getDeviceStatus()));
        vo.setDeviceProjectId(device.getDeviceProjectId());
        vo.setDeviceProjectName(device.getDeviceProjectName());
        vo.setProjectRemark(device.getProjectRemark());
        vo.setOnlineStatus(device.getOnlineStatus());
        vo.setAgentVersion(device.getAgentVersion());
        vo.setPrivateIp(device.getPrivateIp());
        vo.setPublicIp(device.getPublicIp());
        vo.setLastOnlineTime(device.getLastOnlineTime());
        vo.setCreatedTime(device.getCreatedTime());
        return vo;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
