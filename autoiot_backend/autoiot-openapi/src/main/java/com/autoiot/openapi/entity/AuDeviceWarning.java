package com.autoiot.openapi.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("au_device_warning")
public class AuDeviceWarning {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long deviceId;
    private String sn;
    private String mac;
    private Integer warningType;
    private LocalDateTime warningTime;
}
