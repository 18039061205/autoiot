package com.autoiot.project.service;

import org.springframework.stereotype.Component;

import com.autoiot.cache.DeviceCacheSnapshot;
import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.project.entity.AuDevice;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DeviceCacheSupport {

    private final DeviceCacheStore cacheStore;

    public void cache(AuDevice device) {
        cacheStore.cacheDevice(toSnapshot(device));
    }

    public DeviceCacheSnapshot toSnapshot(AuDevice device) {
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
