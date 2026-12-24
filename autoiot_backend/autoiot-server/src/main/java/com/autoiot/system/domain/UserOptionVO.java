package com.autoiot.system.domain;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import lombok.Data;

@Data
public class UserOptionVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String nickName;
    private String phone;
    private String label;
}
