package com.autoiot.auth.domain;

import lombok.Data;

@Data
public class LoginResponse {

    private String token;
    private String userId;
    private String userName;
    private boolean isAdmin;
}
