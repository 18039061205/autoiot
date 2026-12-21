package com.autoiot.openapi.domain;

import lombok.Data;

@Data
public class DeviceRegisterMessage {

    private Integer schemaVersion;
    private String messageId;
    private String sn;
    private String mac;
    private String privateIp;
}
