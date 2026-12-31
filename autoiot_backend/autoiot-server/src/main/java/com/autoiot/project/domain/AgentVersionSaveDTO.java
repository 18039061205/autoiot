package com.autoiot.project.domain;
import java.util.List;
import lombok.Data;
@Data
public class AgentVersionSaveDTO {
    private String version;
    private List<String> deviceTypeIds;
    private String url;
    private String remark;
}
