package com.autoiot.project.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.autoiot.common.Result;
import com.autoiot.project.entity.AuDevice;
import com.autoiot.project.entity.AuProject;
import com.autoiot.project.mapper.AuDeviceMapper;
import com.autoiot.project.mapper.AuProjectMapper;
import com.autoiot.project.service.ProjectSupport;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/project")
@RequiredArgsConstructor
public class StatsController {

    private final AuProjectMapper projectMapper;
    private final AuDeviceMapper deviceMapper;
    private final ProjectSupport support;

    @GetMapping("/stats")
    public Result<Map<String, Long>> stats() {
        if (!support.isAdmin() && support.accessibleProjectIds().isEmpty()) {
            Map<String, Long> empty = new LinkedHashMap<>();
            empty.put("projectCount", 0L);
            empty.put("deviceCount", 0L);
            empty.put("onlineCount", 0L);
            return Result.ok(empty);
        }
        List<Long> projectIds = support.accessibleProjectIds();
        Map<String, Long> data = new LinkedHashMap<>();
        data.put("projectCount", projectIds == null
                ? projectMapper.selectCount(null)
                : projectMapper.selectCount(new LambdaQueryWrapper<AuProject>()
                        .in(AuProject::getId, projectIds)));
        data.put("deviceCount", projectIds == null
                ? deviceMapper.selectCount(null)
                : deviceMapper.selectCount(new LambdaQueryWrapper<AuDevice>()
                        .in(AuDevice::getDeviceProjectId, projectIds)));
        data.put("onlineCount", deviceMapper.selectCount(new LambdaQueryWrapper<AuDevice>()
                .eq(AuDevice::getDeviceStatus, 1)
                .in(projectIds != null, AuDevice::getDeviceProjectId, projectIds)));
        return Result.ok(data);
    }

    @GetMapping("/health")
    public Result<String> health() {
        return Result.ok("ok");
    }
}
