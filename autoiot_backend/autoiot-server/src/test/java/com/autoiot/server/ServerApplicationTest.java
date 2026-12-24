package com.autoiot.server;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.web.servlet.MockMvc;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.openapi.mqtt.MqttGateway;
import com.autoiot.openapi.service.DeviceMaintenanceScheduler;
import com.autoiot.project.config.DeviceCacheBootstrap;

@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:mysql://127.0.0.1:1/autoiot",
        "spring.data.redis.port=1",
        "jwt.secret=01234567890123456789012345678901"
})
class ServerApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DataSource dataSource;

    @MockBean
    private StringRedisTemplate redisTemplate;

    @MockBean
    private RedissonClient redissonClient;

    @MockBean
    private DeviceCacheStore deviceCacheStore;

    @MockBean
    private DeviceCacheBootstrap deviceCacheBootstrap;

    @MockBean
    private MqttGateway mqttGateway;

    @MockBean
    private DeviceMaintenanceScheduler deviceMaintenanceScheduler;

    @Test
    void startsAllBusinessPackagesInOneContext() throws Exception {
        mockMvc.perform(get("/project/devices")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/system/internal/user/alice")).andExpect(status().isNotFound());
    }

    @Test
    @SuppressWarnings("unchecked")
    void authInfoUsesVerifiedIdentity() throws Exception {
        ValueOperations<String, String> values = org.mockito.Mockito.mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(values);
        String token = Jwts.builder().id("test-token").subject("42")
                .claim("userName", "alice").claim("isAdmin", false)
                .issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor("01234567890123456789012345678901".getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/auth/info").header("Authorization", "Bearer " + token)
                        .header("X-User-Id", "999").header("X-Is-Admin", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value("42"))
                .andExpect(jsonPath("$.data.isAdmin").value(false));
    }
}
