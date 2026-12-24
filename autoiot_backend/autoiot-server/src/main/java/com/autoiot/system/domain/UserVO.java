package com.autoiot.system.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import lombok.Data;

@Data
public class UserVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String userName;
    private String nickName;
    private String phone;
    private LocalDate birthday;
    private Integer isAdmin;
    private Integer status;
    private LocalDateTime createdTime;
}
