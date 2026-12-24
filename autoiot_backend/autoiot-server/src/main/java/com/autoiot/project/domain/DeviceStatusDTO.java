package com.autoiot.project.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DeviceStatusDTO {

    @NotNull(message = "设备状态不能为空")
    @Min(value = 0, message = "设备状态无效")
    @Max(value = 2, message = "设备状态无效")
    private Integer deviceStatus;
}
