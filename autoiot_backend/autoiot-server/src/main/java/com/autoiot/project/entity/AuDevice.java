package com.autoiot.project.entity;

import java.time.LocalDateTime;

import com.autoiot.common.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("au_device")
public class AuDevice extends BaseEntity {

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
