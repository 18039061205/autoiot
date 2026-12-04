package com.autoiot.system.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.autoiot.common.Result;
import com.autoiot.common.UserAuthDTO;
import com.autoiot.system.service.UserService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/system/internal")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserService userService;

    @GetMapping("/user/{userName}")
    public Result<UserAuthDTO> getByUserName(@PathVariable String userName) {
        return Result.ok(userService.getByUserName(userName));
    }
}
