package com.autoiot.project.entity;

import com.autoiot.common.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("au_device_type")
public class AuDeviceType extends BaseEntity {

    private String deviceTypeName;
}
