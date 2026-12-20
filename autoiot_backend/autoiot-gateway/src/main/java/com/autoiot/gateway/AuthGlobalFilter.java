package com.autoiot.gateway;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final List<String> WHITE_LIST = List.of("/auth/login", "/actuator/health");
    private static final List<String> DENY_PUBLIC_PREFIXES = List.of("/system/internal/");

    private final ReactiveStringRedisTemplate redisTemplate;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.blacklist-prefix}")
    private String blacklistPrefix;

    @Value("${jwt.user-revoked-before-prefix}")
    private String userRevokedBeforePrefix;

    @Value("${autoiot.internal-api-key}")
    private String internalApiKey;

    public AuthGlobalFilter(ReactiveStringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (DENY_PUBLIC_PREFIXES.stream().anyMatch(path::startsWith)) {
            return errorResponse(exchange, HttpStatus.NOT_FOUND, 404, "资源不存在");
        }
        if (WHITE_LIST.contains(path)) {
            return chain.filter(exchange);
        }

        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return errorResponse(exchange, HttpStatus.UNAUTHORIZED, 401, "未登录或令牌缺失");
        }

        String token = authorization.substring(7);
        final Claims claims;
        try {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (Exception e) {
            return errorResponse(exchange, HttpStatus.UNAUTHORIZED, 401, "登录已失效，请重新登录");
        }

        String jti = claims.getId();
        if (jti == null || jti.isBlank()) {
            return errorResponse(exchange, HttpStatus.UNAUTHORIZED, 401, "令牌格式错误");
        }
        if (claims.getIssuedAt() == null || claims.getSubject() == null || claims.getSubject().isBlank()) {
            return errorResponse(exchange, HttpStatus.UNAUTHORIZED, 401, "令牌格式错误");
        }

        String userId = claims.getSubject();
        Instant issuedAt = claims.getIssuedAt().toInstant();
        return Mono.zip(
                redisTemplate.hasKey(blacklistPrefix + jti).defaultIfEmpty(false),
                redisTemplate.opsForValue().get(userRevokedBeforePrefix + userId).defaultIfEmpty("")
        ).flatMap(state -> {
            if (Boolean.TRUE.equals(state.getT1()) || revokedBefore(issuedAt, state.getT2())) {
                return errorResponse(exchange, HttpStatus.UNAUTHORIZED, 401, "登录已失效，请重新登录");
            }
            String userName = claims.get("userName", String.class);
            Boolean isAdmin = claims.get("isAdmin", Boolean.class);
            ServerHttpRequest request = exchange.getRequest().mutate()
                    .headers(headers -> {
                        headers.remove("X-User-Id");
                        headers.remove("X-User-Name");
                        headers.remove("X-Is-Admin");
                        headers.remove("X-Internal-Api-Key");
                        headers.set("X-User-Id", userId);
                        headers.set("X-User-Name", userName == null ? "" : userName);
                        headers.set("X-Is-Admin", String.valueOf(Boolean.TRUE.equals(isAdmin)));
                        headers.set("X-Internal-Api-Key", internalApiKey);
                    })
                    .build();
            return chain.filter(exchange.mutate().request(request).build());
        });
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

    private Mono<Void> errorResponse(ServerWebExchange exchange, HttpStatus status, int code, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":" + code + ",\"message\":\"" + message + "\",\"data\":null}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
