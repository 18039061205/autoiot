package com.autoiot.openapi.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.common.TimeSupport;
import com.autoiot.openapi.entity.AuDevice;
import com.autoiot.openapi.mapper.AuDeviceBandwidthMapper;
import com.autoiot.openapi.mapper.AuDeviceMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DeviceMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(DeviceMaintenanceScheduler.class);
    private static final String CLEANUP_LOCK = "autoiot:bandwidth:cleanup:lock";

    private final AuDeviceMapper deviceMapper;
    private final AuDeviceBandwidthMapper bandwidthMapper;
    private final DeviceCacheStore cacheStore;
    private final RedissonClient redissonClient;

    @Value("${autoiot.device-online.timeout-minutes:15}")
    private long offlineTimeoutMinutes;

    @Value("${autoiot.bandwidth.retention-days:30}")
    private long retentionDays;

    @Value("${autoiot.bandwidth.cleanup-batch-size:1000}")
    private int cleanupBatchSize;

    @Scheduled(fixedDelayString = "${autoiot.device-online.check-interval-ms:60000}")
    public void markTimeoutDevicesOffline() {
        LocalDateTime now = TimeSupport.now();
        LocalDateTime cutoff = now.minusMinutes(offlineTimeoutMinutes);
        List<AuDevice> devices = deviceMapper.selectList(new LambdaQueryWrapper<AuDevice>()
                .eq(AuDevice::getOnlineStatus, 1)
                .and(w -> w.lt(AuDevice::getLastOnlineTime, cutoff).or().isNull(AuDevice::getLastOnlineTime)));
        for (AuDevice device : devices) {
            if (deviceMapper.markOfflineIfStale(device.getId(), cutoff, now) > 0) {
                cacheStore.removeDevice(device.getDeviceSn());
            }
        }
    }

    @Scheduled(cron = "0 30 2 * * ?", zone = "Asia/Shanghai")
    public void cleanupExpiredBandwidth() {
        RLock lock = redissonClient.getLock(CLEANUP_LOCK);
        boolean locked = false;
        try {
            locked = lock.tryLock(0, 30, TimeUnit.MINUTES);
            if (!locked) {
                return;
            }
            LocalDateTime cutoff = TimeSupport.now().minusDays(retentionDays);
            int deleted = 0;
            int batch;
            do {
                batch = bandwidthMapper.deleteExpired(cutoff, cleanupBatchSize);
                deleted += batch;
            } while (batch == cleanupBatchSize);
            log.info("带宽数据清理完成，截止时间={}，删除={}条", cutoff, deleted);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
