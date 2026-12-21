package com.autoiot.cache;

import java.time.Duration;
import java.util.Collection;
import java.util.concurrent.ThreadLocalRandom;

import org.redisson.api.RBloomFilter;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public class DeviceCacheStore {

    public static final String BLOOM_KEY = "autoiot:device:bloom";
    public static final String DEVICE_KEY_PREFIX = "autoiot:device:sn:";
    private static final String NULL_MARKER = "__AUTOIT_DEVICE_NULL__";
    private static final long EXPECTED_DEVICES = 1_000_000L;
    private static final double FALSE_POSITIVE_PROBABILITY = 0.01D;
    private static final Duration NULL_TTL = Duration.ofMinutes(5);
    private static final long BASE_TTL_SECONDS = 3600L;
    private static final int TTL_JITTER_SECONDS = 600;

    private final RedissonClient redissonClient;
    private final ObjectMapper objectMapper;
    private final RBloomFilter<String> bloomFilter;

    public DeviceCacheStore(RedissonClient redissonClient, ObjectMapper objectMapper) {
        this.redissonClient = redissonClient;
        this.objectMapper = objectMapper;
        this.bloomFilter = redissonClient.getBloomFilter(BLOOM_KEY);
        this.bloomFilter.tryInit(EXPECTED_DEVICES, FALSE_POSITIVE_PROBABILITY);
    }

    public void addToBloom(String sn) {
        bloomFilter.add(sn);
    }

    public void populateBloom(Collection<String> sns) {
        bloomFilter.tryInit(EXPECTED_DEVICES, FALSE_POSITIVE_PROBABILITY);
        if (!sns.isEmpty()) {
            bloomFilter.add(sns);
        }
    }

    public DeviceCacheLookup lookup(String sn) {
        RBucket<String> bucket = bucket(sn);
        String value = bucket.get();
        if (NULL_MARKER.equals(value)) {
            return DeviceCacheLookup.of(DeviceCacheLookup.State.NULL_CACHED);
        }
        if (value != null) {
            try {
                return DeviceCacheLookup.hit(objectMapper.readValue(value, DeviceCacheSnapshot.class));
            } catch (JsonProcessingException e) {
                bucket.delete();
            }
        }
        if (!bloomFilter.contains(sn)) {
            return DeviceCacheLookup.of(DeviceCacheLookup.State.BLOOM_MISS);
        }
        return DeviceCacheLookup.of(DeviceCacheLookup.State.CACHE_MISS);
    }

    public void cacheDevice(DeviceCacheSnapshot device) {
        cacheDevice(device.getDeviceSn(), device, knownDeviceTtl());
    }

    public void cacheDevice(String sn, DeviceCacheSnapshot device, Duration ttl) {
        try {
            bucket(sn).set(objectMapper.writeValueAsString(device), ttl);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("设备缓存序列化失败", e);
        }
    }

    public void cacheNull(String sn) {
        bucket(sn).set(NULL_MARKER, NULL_TTL);
    }

    public void removeDevice(String sn) {
        bucket(sn).delete();
    }

    private RBucket<String> bucket(String sn) {
        return redissonClient.getBucket(DEVICE_KEY_PREFIX + sn);
    }

    private Duration knownDeviceTtl() {
        int jitter = ThreadLocalRandom.current().nextInt(TTL_JITTER_SECONDS + 1);
        return Duration.ofSeconds(BASE_TTL_SECONDS + jitter);
    }
}
