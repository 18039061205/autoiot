package com.autoiot.project.domain;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import lombok.Data;

@Data
public class UserProjectVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;
    private String nickName;
    private String phone;
    private Integer projectRole;
}
