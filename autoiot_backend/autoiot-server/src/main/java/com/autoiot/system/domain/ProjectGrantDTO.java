package com.autoiot.system.domain;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import lombok.Data;

@Data
public class ProjectGrantDTO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private Integer projectRole;
}
