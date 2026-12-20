package com.autoiot.project.domain;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import lombok.Data;

@Data
public class ProjectOptionVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String projectName;
    private Integer projectRole;
}
