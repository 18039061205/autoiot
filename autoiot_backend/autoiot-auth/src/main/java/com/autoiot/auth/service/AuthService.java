package com.autoiot.auth.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.autoiot.auth.client.SystemUserClient;
import com.autoiot.auth.domain.LoginRequest;
import com.autoiot.auth.domain.LoginResponse;
import com.autoiot.common.BusinessException;
import com.autoiot.common.Result;
import com.autoiot.common.ResultCode;
import com.autoiot.common.UserAuthDTO;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SystemUserClient systemUserClient;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.blacklist-prefix}")
    private String blacklistPrefix;

    @Value("${jwt.ttl-hours}")
    private long ttlHours;

    @Value("${security.login-rate-limit.max-failures:5}")
    private long maxFailures;

    @Value("${security.login-rate-limit.window-minutes:15}")
    private long rateLimitWindowMinutes;

    public LoginResponse login(LoginRequest request, String clientIp) {
        String rateLimitKey = loginFailureKey(request.getUserName(), clientIp);
        String failures = redisTemplate.opsForValue().get(rateLimitKey);
        if (hasReachedLimit(failures)) {
            throw new BusinessException(ResultCode.LOGIN_RATE_LIMITED, "登录失败次数过多，请稍后再试");
        }
        try {
            LoginResponse response = authenticate(request);
            redisTemplate.delete(rateLimitKey);
            return response;
        } catch (BusinessException e) {
            if (e.getCode() == ResultCode.LOGIN_FAIL || e.getCode() == ResultCode.USER_DISABLED) {
                recordLoginFailure(rateLimitKey);
            }
            throw e;
        }
    }

    private LoginResponse authenticate(LoginRequest request) {
        Result<UserAuthDTO> result = systemUserClient.getByUserName(request.getUserName());
        if (result == null || result.getCode() != ResultCode.SUCCESS || result.getData() == null) {
            throw new BusinessException(ResultCode.LOGIN_FAIL, "用户不存在");
        }
        UserAuthDTO user = result.getData();
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.USER_DISABLED, "账号已停用，请联系管理员");
        }
        if (user.getIsDeleted() != null && user.getIsDeleted() == 1) {
            throw new BusinessException(ResultCode.LOGIN_FAIL, "用户不存在");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.LOGIN_FAIL, "用户名或密码错误");
        }

        long now = System.currentTimeMillis();
        long exp = now + Duration.ofHours(ttlHours).toMillis();
        String jti = UUID.randomUUID().toString();
        boolean admin = user.getIsAdmin() != null && user.getIsAdmin() == 1;

        String token = Jwts.builder()
                .id(jti)
                .subject(String.valueOf(user.getId()))
                .claim("userName", user.getUserName())
                .claim("isAdmin", admin)
                .issuedAt(new Date(now))
                .expiration(new Date(exp))
                .signWith(key())
                .compact();

        LoginResponse response = new LoginResponse();
        response.setToken(token);
        response.setUserId(String.valueOf(user.getId()));
        response.setUserName(user.getUserName());
        response.setAdmin(admin);
        return response;
    }

    private void recordLoginFailure(String key) {
        Long failures = redisTemplate.opsForValue().increment(key);
        if (failures != null && failures == 1) {
            redisTemplate.expire(key, Duration.ofMinutes(rateLimitWindowMinutes));
        }
    }

    private boolean hasReachedLimit(String failures) {
        if (failures == null || failures.isBlank()) {
            return false;
        }
        try {
            return Long.parseLong(failures) >= maxFailures;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private String loginFailureKey(String userName, String clientIp) {
        String name = userName == null ? "" : userName.trim().toLowerCase(Locale.ROOT);
        String ip = clientIp == null ? "unknown" : clientIp;
        return "autoiot:login-failure:" + name + ":" + ip;
    }

    public void logout(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return;
        }
        try {
            Claims claims = parse(authorization.substring(7));
            long remain = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (remain > 0 && claims.getId() != null) {
                redisTemplate.opsForValue().set(blacklistPrefix + claims.getId(), "1", Duration.ofMillis(remain));
            }
        } catch (Exception ignored) {
            // 令牌本身已无效时无需加入黑名单
        }
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
    }

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
