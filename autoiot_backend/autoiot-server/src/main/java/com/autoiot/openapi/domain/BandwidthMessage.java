package com.autoiot.openapi.domain;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class BandwidthMessage {

    private Integer schemaVersion;
    private String messageId;
    private String sn;
    private String mac;
    private BigDecimal uploadSpeed;
    private String collectTime;
    private String receiveTime;
}
