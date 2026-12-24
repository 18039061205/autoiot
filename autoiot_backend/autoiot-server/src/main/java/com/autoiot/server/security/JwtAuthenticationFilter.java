package com.autoiot.server.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> IDENTITY_HEADERS = Set.of(
            "x-user-id", "x-user-name", "x-is-admin", "x-internal-api-key");

    private final StringRedisTemplate redisTemplate;
    private final SecretKey key;
    private final String blacklistPrefix;
    private final String userRevokedBeforePrefix;

    public JwtAuthenticationFilter(StringRedisTemplate redisTemplate,
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.blacklist-prefix}") String blacklistPrefix,
            @Value("${jwt.user-revoked-before-prefix}") String userRevokedBeforePrefix) {
        this.redisTemplate = redisTemplate;
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.blacklistPrefix = blacklistPrefix;
        this.userRevokedBeforePrefix = userRevokedBeforePrefix;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/system/internal/")) {
            error(response, HttpStatus.NOT_FOUND, "资源不存在");
            return;
        }
        if (path.equals("/auth/login") || path.equals("/actuator/health")) {
            chain.doFilter(new TrustedRequest(request, Map.of()), response);
            return;
        }
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            error(response, HttpStatus.UNAUTHORIZED, "未登录或令牌缺失");
            return;
        }
        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(authorization.substring(7)).getPayload();
        } catch (Exception e) {
            error(response, HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
            return;
        }
        String userId = claims.getSubject();
        String jti = claims.getId();
        if (jti == null || jti.isBlank() || userId == null || userId.isBlank() || claims.getIssuedAt() == null) {
            error(response, HttpStatus.UNAUTHORIZED, "令牌格式错误");
            return;
        }
        String revokedBefore = redisTemplate.opsForValue().get(userRevokedBeforePrefix + userId);
        if (Boolean.TRUE.equals(redisTemplate.hasKey(blacklistPrefix + jti))
                || revokedBefore(claims.getIssuedAt().toInstant(), revokedBefore)) {
            error(response, HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
            return;
        }
        String userName = claims.get("userName", String.class);
        Boolean isAdmin = claims.get("isAdmin", Boolean.class);
        chain.doFilter(new TrustedRequest(request, Map.of(
                "X-User-Id", userId,
                "X-User-Name", userName == null ? "" : userName,
                "X-Is-Admin", String.valueOf(Boolean.TRUE.equals(isAdmin)))), response);
    }

    private boolean revokedBefore(Instant issuedAt, String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        try {
            return issuedAt.getEpochSecond() <= Long.parseLong(value);
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private void error(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"code\":" + status.value() + ",\"message\":\"" + message + "\",\"data\":null}");
    }

    private static class TrustedRequest extends HttpServletRequestWrapper {

        private final Map<String, String> trustedHeaders;

        TrustedRequest(HttpServletRequest request, Map<String, String> trustedHeaders) {
            super(request);
            this.trustedHeaders = trustedHeaders;
        }

        @Override
        public String getHeader(String name) {
            if (IDENTITY_HEADERS.contains(name.toLowerCase(java.util.Locale.ROOT))) {
                return trustedHeaders.entrySet().stream()
                        .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                        .map(Map.Entry::getValue).findFirst().orElse(null);
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            String value = getHeader(name);
            if (IDENTITY_HEADERS.contains(name.toLowerCase(java.util.Locale.ROOT))) {
                return Collections.enumeration(value == null ? Set.of() : Set.of(value));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>();
            Collections.list(super.getHeaderNames()).stream()
                    .filter(name -> !IDENTITY_HEADERS.contains(name.toLowerCase(java.util.Locale.ROOT)))
                    .forEach(names::add);
            names.addAll(trustedHeaders.keySet());
            return Collections.enumeration(names);
        }
    }
}
