package com.autoiot.system.domain;

import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import lombok.Data;

@Data
public class GrantRequest {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;
    private List<ProjectGrantDTO> projects;
}
