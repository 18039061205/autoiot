package com.autoiot.project.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeviceTypeSaveDTO {

    @NotBlank(message = "设备类型名称不能为空")
    @Size(max = 100, message = "设备类型名称最多100个字符")
    private String deviceTypeName;
}
