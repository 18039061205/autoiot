package com.autoiot.project.domain;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProjectSaveDTO {

    @NotBlank(message = "项目名称不能为空")
    @Size(max = 100, message = "项目名称最多100个字符")
    private String projectName;
    @Size(max = 500, message = "项目描述最多500个字符")
    private String projectDescription;
    @Size(max = 255, message = "项目地址最多255个字符")
    private String projectAddr;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @NotNull(message = "项目启动时间不能为空")
    private LocalDateTime projectStartTime;

    @NotNull(message = "项目状态不能为空")
    @Min(value = 0, message = "项目状态无效")
    @Max(value = 4, message = "项目状态无效")
    private Integer projectStatus;
    @NotNull(message = "项目负责人不能为空")
    private Long projectUserId;
}
