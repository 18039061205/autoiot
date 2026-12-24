package com.autoiot.auth.client;

import org.springframework.stereotype.Component;

import com.autoiot.common.Result;
import com.autoiot.common.UserAuthDTO;
import com.autoiot.system.service.UserService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class LocalSystemUserClient implements SystemUserClient {

    private final UserService userService;

    @Override
    public Result<UserAuthDTO> getByUserName(String userName) {
        return Result.ok(userService.getByUserName(userName));
    }
}
