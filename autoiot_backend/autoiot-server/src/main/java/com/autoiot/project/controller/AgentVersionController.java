package com.autoiot.project.controller;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.autoiot.common.Result;
import com.autoiot.project.domain.*;
import com.autoiot.project.service.AgentVersionService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.RequiredArgsConstructor;
@RestController
@RequestMapping("/project/agent-version")
@RequiredArgsConstructor
public class AgentVersionController {
    private final AgentVersionService service;
    @GetMapping("/page") public Result<IPage<AgentVersionVO>> page(@Valid AgentVersionQueryDTO query) {
        return Result.ok(service.page(query));
    }
    @PostMapping public Result<Void> create(@RequestBody AgentVersionSaveDTO dto) {
        service.create(dto); return Result.ok();
    }
    @PutMapping("/{id}") public Result<Void> update(@PathVariable Long id, @RequestBody AgentVersionSaveDTO dto) {
        service.update(id, dto); return Result.ok();
    }
    @DeleteMapping("/{id}") public Result<Void> delete(@PathVariable Long id) {
        service.delete(id); return Result.ok();
    }
}
