package com.autoiot.openapi.domain;

import lombok.Data;

@Data
public class DeviceStatusMessage {

    private String sn;
    private String status;
    private String agentVersion;
}
