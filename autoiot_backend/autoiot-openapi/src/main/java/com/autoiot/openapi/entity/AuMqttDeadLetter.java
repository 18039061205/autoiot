package com.autoiot.openapi.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("au_mqtt_dead_letter")
public class AuMqttDeadLetter {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String topic;
    private String messageId;
    private String payload;
    private String errorType;
    private String errorMessage;
    private LocalDateTime receivedTime;
}
