package com.autoiot.auth.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.autoiot.auth.domain.LoginRequest;
import com.autoiot.auth.domain.LoginResponse;
import com.autoiot.auth.service.AuthService;
import com.autoiot.common.Result;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody @Valid LoginRequest request, HttpServletRequest servletRequest) {
        return Result.ok(authService.login(request, servletRequest.getRemoteAddr()));
    }

    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.logout(authorization);
        return Result.ok();
    }

    @GetMapping("/info")
    public Result<LoginResponse> info(HttpServletRequest request) {
        LoginResponse response = new LoginResponse();
        response.setUserId(request.getHeader("X-User-Id"));
        response.setUserName(request.getHeader("X-User-Name"));
        response.setAdmin(Boolean.parseBoolean(request.getHeader("X-Is-Admin")));
        return Result.ok(response);
    }
}
