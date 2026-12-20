package com.autoiot.project.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProjectQueryDTO {

    @Size(max = 100, message = "项目名称最多100个字符")
    private String projectName;
    private Integer projectStatus;
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页最多100条")
    private Integer pageSize;
}
