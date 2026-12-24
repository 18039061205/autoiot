package com.autoiot.openapi.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.autoiot.common.TimeSupport;
import com.autoiot.openapi.entity.AuDeviceWarning;
import com.autoiot.openapi.mapper.AuDeviceWarningMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WarningService {

    public static final int TYPE_UNKNOWN_DEVICE = 1;
    public static final int TYPE_SN_MAC_MISMATCH = 2;

    private static final String DEDUP_PREFIX = "autoiot:device:warning:dedup:";
    private static final String LATEST_PREFIX = "autoiot:device:warning:latest:";
    private static final String LOCK_PREFIX = "autoiot:device:warning:lock:";

    private final RedissonClient redissonClient;
    private final AuDeviceWarningMapper warningMapper;
    private final ObjectMapper objectMapper;

    @Value("${autoiot.warning.ttl-hours:24}")
    private long ttlHours;

    public void record(int warningType, Long deviceId, String sn, String mac) {
        String identity = warningType + ":" + sn;
        RLock lock = redissonClient.getLock(LOCK_PREFIX + identity);
        boolean locked = false;
        try {
            locked = lock.tryLock(2, 10, TimeUnit.SECONDS);
            if (!locked) {
                return;
            }
            LocalDateTime now = TimeSupport.now();
            Duration ttl = Duration.ofHours(ttlHours);
            RBucket<String> dedup = redissonClient.getBucket(DEDUP_PREFIX + identity);
            if (!dedup.isExists()
                    && warningMapper.countRecent(warningType, sn, now.minusHours(ttlHours)) == 0) {
                AuDeviceWarning warning = new AuDeviceWarning();
                warning.setDeviceId(deviceId);
                warning.setSn(sn);
                warning.setMac(mac);
                warning.setWarningType(warningType);
                warning.setWarningTime(now);
                warningMapper.insert(warning);
                dedup.set("1", ttl);
            }
            redissonClient.getBucket(LATEST_PREFIX + identity).set(
                    latestPayload(deviceId, sn, mac, warningType, now),
                    ttl
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("告警缓存序列化失败", e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private String latestPayload(Long deviceId, String sn, String mac, int warningType, LocalDateTime time)
            throws JsonProcessingException {
        return objectMapper.writeValueAsString(new WarningCache(deviceId, sn, mac, warningType, time));
    }

    private record WarningCache(Long deviceId, String sn, String mac, int warningType, LocalDateTime warningTime) {
    }
}
