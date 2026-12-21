package com.autoiot.project.config;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.autoiot.cache.DeviceCacheSnapshot;
import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.project.entity.AuDevice;
import com.autoiot.project.mapper.AuDeviceMapper;
import com.autoiot.project.service.DeviceCacheSupport;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DeviceCacheBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DeviceCacheBootstrap.class);

    private final AuDeviceMapper deviceMapper;
    private final DeviceCacheStore cacheStore;
    private final DeviceCacheSupport cacheSupport;

    @Override
    public void run(ApplicationArguments args) {
        List<AuDevice> devices = deviceMapper.selectList(null);
        cacheStore.populateBloom(devices.stream().map(AuDevice::getDeviceSn).toList());
        for (AuDevice device : devices) {
            DeviceCacheSnapshot snapshot = cacheSupport.toSnapshot(device);
            cacheStore.cacheDevice(snapshot);
        }
        log.info("设备缓存回填完成，共 {} 台设备", devices.size());
    }
}
