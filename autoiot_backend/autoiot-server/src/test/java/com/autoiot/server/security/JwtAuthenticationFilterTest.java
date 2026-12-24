package com.autoiot.server.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "01234567890123456789012345678901";
    private StringRedisTemplate redis;
    private ValueOperations<String, String> values;
    private JwtAuthenticationFilter filter;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        filter = new JwtAuthenticationFilter(redis, SECRET, "blacklist:", "revoked:");
    }

    @Test
    void loginDropsClientIdentityHeaders() throws Exception {
        MockHttpServletRequest request = request("/auth/login");
        request.addHeader("X-User-Id", "999");
        request.addHeader("X-Internal-Api-Key", "forged");
        AtomicReference<HttpServletRequest> seen = new AtomicReference<>();

        filter.doFilter(request, new MockHttpServletResponse(), capture(seen));

        assertNull(seen.get().getHeader("X-User-Id"));
        assertNull(seen.get().getHeader("X-Internal-Api-Key"));
    }

    @Test
    void protectedRequestRequiresToken() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request("/project/devices"), response, (req, res) -> {
            throw new AssertionError("Request should have been rejected");
        });

        assertEquals(401, response.getStatus());
    }

    @Test
    void signedTokenReplacesClientIdentityHeaders() throws Exception {
        MockHttpServletRequest request = request("/system/users");
        request.addHeader("Authorization", "Bearer " + token());
        request.addHeader("X-User-Id", "999");
        request.addHeader("X-Is-Admin", "true");
        request.addHeader("X-Internal-Api-Key", "forged");
        AtomicReference<HttpServletRequest> seen = new AtomicReference<>();

        filter.doFilter(request, new MockHttpServletResponse(), capture(seen));

        assertEquals("42", seen.get().getHeader("X-User-Id"));
        assertEquals("alice", seen.get().getHeader("X-User-Name"));
        assertEquals("false", seen.get().getHeader("X-Is-Admin"));
        assertNull(seen.get().getHeader("X-Internal-Api-Key"));
        verify(redis).hasKey("blacklist:token-id");
    }

    @Test
    void internalEndpointRemainsInaccessible() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request("/system/internal/user/alice"), response, (req, res) -> {
            throw new AssertionError("Request should have been rejected");
        });

        assertEquals(404, response.getStatus());
    }

    private MockHttpServletRequest request(String path) {
        return new MockHttpServletRequest("GET", path);
    }

    private FilterChain capture(AtomicReference<HttpServletRequest> seen) {
        return (req, res) -> seen.set((HttpServletRequest) req);
    }

    private String token() {
        return Jwts.builder().id("token-id").subject("42").claim("userName", "alice")
                .claim("isAdmin", false).issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8))).compact();
    }
}
