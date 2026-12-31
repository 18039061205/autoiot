package com.autoiot.project.domain;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import lombok.Data;

@Data
public class DeviceVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long deviceTypeId;

    private String deviceTypeName;
    private String deviceSn;
    private String deviceMac;
    private Integer deviceStatus;
    private String deviceStatusName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long deviceProjectId;

    private String deviceProjectName;
    private String projectRemark;
    private Integer onlineStatus;
    private String privateIp;
    private String publicIp;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastOnlineTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdTime;
    private String agentVersion;
}
