package com.autoiot.project.domain;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DeviceBindDTO {

    @NotNull(message = "项目ID不能为空")
    private Long projectId;
}
