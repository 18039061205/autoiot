package com.autoiot.auth.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
public class LoginResponse {

    private String token;
    private String userId;
    private String userName;

    @JsonProperty("isAdmin")
    private boolean isAdmin;
}
