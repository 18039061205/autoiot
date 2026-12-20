package com.autoiot.project.entity;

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
}
