package com.autoiot.project.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.autoiot.common.Result;

@RestController
@RequestMapping("/project")
public class StatsController {

    @GetMapping("/stats")
    public Result<Map<String, Long>> stats() {
        Map<String, Long> data = new LinkedHashMap<>();
        data.put("projectCount", 0L);
        data.put("deviceCount", 0L);
        data.put("onlineCount", 0L);
        return Result.ok(data);
    }

    @GetMapping("/health")
    public Result<String> health() {
        return Result.ok("ok");
    }
}
