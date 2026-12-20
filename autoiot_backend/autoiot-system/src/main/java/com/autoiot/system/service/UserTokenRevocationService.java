package com.autoiot.system.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserTokenRevocationService {

    private final StringRedisTemplate redisTemplate;

    @Value("${jwt.user-revoked-before-prefix}")
    private String revokedBeforePrefix;

    @Value("${jwt.user-revoked-before-ttl-hours:25}")
    private long ttlHours;

    public void revoke(Long userId) {
        if (userId == null) {
            return;
        }
        String value = String.valueOf(Instant.now().getEpochSecond());
        redisTemplate.opsForValue().set(
                revokedBeforePrefix + userId,
                value,
                Duration.ofHours(ttlHours)
        );
    }
}
