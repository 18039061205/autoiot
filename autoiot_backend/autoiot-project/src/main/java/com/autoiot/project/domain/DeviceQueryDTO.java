package com.autoiot.project.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeviceQueryDTO {

    @Size(max = 16, message = "设备SN最多16个字符")
    private String deviceSn;
    private Integer deviceStatus;
    private Long deviceTypeId;
    private Long projectId;
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页最多100条")
    private Integer pageSize;
}
