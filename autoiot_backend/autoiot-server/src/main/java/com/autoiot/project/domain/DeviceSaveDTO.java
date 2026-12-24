package com.autoiot.project.domain;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeviceSaveDTO {

    @NotNull(message = "设备类型不能为空")
    private Long deviceTypeId;
    @NotNull(message = "MAC地址不能为空")
    @Pattern(
            regexp = "^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$",
            message = "MAC地址格式不正确"
    )
    private String deviceMac;
    @NotNull(message = "设备状态不能为空")
    private Integer deviceStatus;
    private Long deviceProjectId;
    @Size(max = 200, message = "设备项目备注最多200字")
    private String projectRemark;
}
