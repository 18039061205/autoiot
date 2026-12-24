package com.autoiot.auth.client;

import com.autoiot.common.Result;
import com.autoiot.common.UserAuthDTO;

public interface SystemUserClient {

    Result<UserAuthDTO> getByUserName(String userName);
}
