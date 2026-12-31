package com.autoiot.project.domain;
import java.util.List;
import java.time.LocalDateTime;
public record AgentVersionVO(String id, String version, List<String> deviceTypeIds,
        List<String> deviceTypeNames, String url, String remark, LocalDateTime createdTime) {}
