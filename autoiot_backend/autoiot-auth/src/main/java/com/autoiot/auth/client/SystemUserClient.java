package com.autoiot.auth.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.autoiot.common.Result;
import com.autoiot.common.UserAuthDTO;

@FeignClient(
        name = "autoiot-system",
        url = "${AUTOIOT_SYSTEM_SERVICE_URL:http://127.0.0.1:8082}",
        path = "/system/internal"
)
public interface SystemUserClient {

    @GetMapping("/user/{userName}")
    Result<UserAuthDTO> getByUserName(@PathVariable("userName") String userName);
}
