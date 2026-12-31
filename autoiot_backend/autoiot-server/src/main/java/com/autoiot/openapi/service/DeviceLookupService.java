package com.autoiot.openapi.service;

import org.springframework.stereotype.Service;

import com.autoiot.cache.DeviceCacheLookup;
import com.autoiot.cache.DeviceCacheSnapshot;
import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.openapi.entity.AuDevice;
import com.autoiot.openapi.mapper.AuDeviceMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeviceLookupService {

    private final DeviceCacheStore cacheStore;
    private final AuDeviceMapper deviceMapper;

    public DeviceCacheSnapshot resolve(String sn) {
        DeviceCacheLookup lookup = cacheStore.lookup(sn);
        if (lookup.state() == DeviceCacheLookup.State.HIT) {
            return lookup.device();
        }
        if (lookup.state() == DeviceCacheLookup.State.NULL_CACHED
                || lookup.state() == DeviceCacheLookup.State.BLOOM_MISS) {
            cacheStore.cacheNull(sn);
            return null;
        }
        AuDevice device = findBySn(sn);
        if (device == null) {
            cacheStore.cacheNull(sn);
            return null;
        }
        DeviceCacheSnapshot snapshot = toSnapshot(device);
        cacheStore.cacheDevice(snapshot);
        return snapshot;
    }

    private AuDevice findBySn(String sn) {
        return deviceMapper.selectOne(new LambdaQueryWrapper<AuDevice>()
                .eq(AuDevice::getDeviceSn, sn)
                .last("limit 1"));
    }

    private DeviceCacheSnapshot toSnapshot(AuDevice device) {
        DeviceCacheSnapshot snapshot = new DeviceCacheSnapshot();
        snapshot.setId(device.getId());
        snapshot.setDeviceTypeId(device.getDeviceTypeId());
        snapshot.setDeviceTypeName(device.getDeviceTypeName());
        snapshot.setDeviceSn(device.getDeviceSn());
        snapshot.setDeviceMac(device.getDeviceMac());
        snapshot.setDeviceStatus(device.getDeviceStatus());
        snapshot.setDeviceProjectId(device.getDeviceProjectId());
        snapshot.setDeviceProjectName(device.getDeviceProjectName());
        snapshot.setProjectRemark(device.getProjectRemark());
        snapshot.setOnlineStatus(device.getOnlineStatus());
        snapshot.setAgentVersion(device.getAgentVersion());
        snapshot.setPrivateIp(device.getPrivateIp());
        snapshot.setPublicIp(device.getPublicIp());
        snapshot.setLastOnlineTime(device.getLastOnlineTime());
        return snapshot;
    }
}
