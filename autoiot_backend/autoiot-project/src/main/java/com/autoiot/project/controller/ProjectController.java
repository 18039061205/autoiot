package com.autoiot.project.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.autoiot.common.Result;
import com.autoiot.project.domain.ProjectOptionVO;
import com.autoiot.project.domain.ProjectQueryDTO;
import com.autoiot.project.domain.ProjectSaveDTO;
import com.autoiot.project.domain.ProjectVO;
import com.autoiot.project.domain.UserProjectVO;
import com.autoiot.project.service.ProjectService;
import com.baomidou.mybatisplus.core.metadata.IPage;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/project")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping("/page")
    public Result<IPage<ProjectVO>> page(@Valid ProjectQueryDTO query) {
        return Result.ok(projectService.page(query));
    }

    @GetMapping("/options")
    public Result<List<ProjectOptionVO>> options(@RequestParam(required = false) String keyword) {
        return Result.ok(projectService.options(keyword));
    }

    @GetMapping("/{id}")
    public Result<ProjectVO> detail(@PathVariable Long id) {
        return Result.ok(projectService.detail(id));
    }

    @PostMapping
    public Result<Void> create(@RequestBody @Valid ProjectSaveDTO dto) {
        projectService.create(dto);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid ProjectSaveDTO dto) {
        projectService.update(id, dto);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        projectService.delete(id);
        return Result.ok();
    }

    @GetMapping("/{id}/users")
    public Result<List<UserProjectVO>> users(@PathVariable Long id) {
        return Result.ok(projectService.users(id));
    }
}
