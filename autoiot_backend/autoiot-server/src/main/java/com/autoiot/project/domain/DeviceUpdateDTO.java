package com.autoiot.project.domain;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeviceUpdateDTO {

    private Long deviceTypeId;
    private Integer deviceStatus;
    private Long deviceProjectId;
    @Size(max = 200, message = "设备项目备注最多200字")
    private String projectRemark;
}
