package com.autoiot.project.config;

import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.cache.RedissonClientFactory;
import com.fasterxml.jackson.databind.ObjectMapper;

@Configuration
public class DeviceCacheConfig {

    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient(
            @Value("${spring.data.redis.host}") String host,
            @Value("${spring.data.redis.port:6379}") int port,
            @Value("${spring.data.redis.password:}") String password,
            @Value("${spring.data.redis.database:0}") int database
    ) {
        return RedissonClientFactory.create(host, port, password, database);
    }

    @Bean
    public DeviceCacheStore deviceCacheStore(RedissonClient redissonClient, ObjectMapper objectMapper) {
        return new DeviceCacheStore(redissonClient, objectMapper);
    }
}
