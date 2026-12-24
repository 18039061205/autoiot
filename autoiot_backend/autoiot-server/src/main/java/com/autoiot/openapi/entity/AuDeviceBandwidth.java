package com.autoiot.openapi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("au_device_bandwidth")
public class AuDeviceBandwidth {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long deviceId;
    private String sn;
    private String mac;
    private BigDecimal uploadSpeed;
    private LocalDateTime collectTime;
    private LocalDateTime receiveTime;
    private LocalDateTime uploadTime;
}
