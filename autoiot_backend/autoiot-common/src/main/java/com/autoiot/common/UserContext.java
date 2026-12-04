package com.autoiot.common;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

public final class UserContext {

    private UserContext() {
    }

    private static HttpServletRequest request() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    public static Long getUserIdOrNull() {
        HttpServletRequest request = request();
        if (request == null) {
            return null;
        }
        String value = request.getHeader("X-User-Id");
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String getUserNameOrNull() {
        HttpServletRequest request = request();
        return request == null ? null : request.getHeader("X-User-Name");
    }

    public static boolean isAdmin() {
        HttpServletRequest request = request();
        return request != null && Boolean.parseBoolean(request.getHeader("X-Is-Admin"));
    }
}
