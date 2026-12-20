package com.autoiot.project.domain;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import lombok.Data;

@Data
public class ProjectVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String projectName;
    private String projectDescription;
    private String projectAddr;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime projectStartTime;

    private Integer projectStatus;
    private String projectStatusName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectUserId;

    private String projectUserName;
    private Integer projectRole;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdTime;
}
