package com.autoiot.cache;

import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;

@Data
public class DeviceCacheSnapshot implements Serializable {

    private Long id;
    private Long deviceTypeId;
    private String deviceTypeName;
    private String deviceSn;
    private String deviceMac;
    private Integer deviceStatus;
    private Long deviceProjectId;
    private String deviceProjectName;
    private String projectRemark;
    private Integer onlineStatus;
    private String privateIp;
    private String publicIp;
    private LocalDateTime lastOnlineTime;
    private String agentVersion;
}
