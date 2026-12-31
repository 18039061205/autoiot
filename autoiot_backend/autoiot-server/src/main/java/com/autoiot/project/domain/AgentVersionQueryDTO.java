package com.autoiot.project.domain;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class AgentVersionQueryDTO {
    @Size(max = 32, message = "版本号最多32字符") private String version;
    @Min(1) private Integer pageNum;
    @Min(1) @Max(100) private Integer pageSize;
}
