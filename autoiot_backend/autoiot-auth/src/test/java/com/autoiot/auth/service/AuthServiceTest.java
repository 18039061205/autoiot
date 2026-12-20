package com.autoiot.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import com.autoiot.auth.client.SystemUserClient;
import com.autoiot.auth.domain.LoginRequest;
import com.autoiot.common.BusinessException;
import com.autoiot.common.ResultCode;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private SystemUserClient systemUserClient;
    @Mock
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "maxFailures", 5L);
        ReflectionTestUtils.setField(authService, "rateLimitWindowMinutes", 15L);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void loginShouldRejectAccountAndIpAfterTooManyFailures() {
        LoginRequest request = new LoginRequest();
        request.setUserName("admin");
        request.setPassword("password");
        when(valueOperations.get("autoiot:login-failure:admin:127.0.0.1")).thenReturn("5");

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.login(request, "127.0.0.1")
        );

        assertEquals(ResultCode.LOGIN_RATE_LIMITED, exception.getCode());
        verify(systemUserClient, never()).getByUserName("admin");
    }
}
