package com.autoiot.auth.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

class LoginResponseTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldSerializeAdminFlagAsIsAdmin() throws Exception {
        LoginResponse response = new LoginResponse();
        response.setToken("token");
        response.setUserId("1");
        response.setUserName("admin");
        response.setAdmin(true);

        String json = objectMapper.writeValueAsString(response);

        assertTrue(json.contains("\"isAdmin\":true"), json);
        assertFalse(json.contains("\"admin\":"), json);
    }
}
