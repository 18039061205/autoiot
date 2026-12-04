package com.autoiot.system.controller;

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
import com.autoiot.system.domain.GrantRequest;
import com.autoiot.system.domain.ProjectGrantDTO;
import com.autoiot.system.domain.UserQueryDTO;
import com.autoiot.system.domain.UserSaveDTO;
import com.autoiot.system.domain.UserVO;
import com.autoiot.system.service.UserService;
import com.baomidou.mybatisplus.core.metadata.IPage;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/system/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/page")
    public Result<IPage<UserVO>> page(UserQueryDTO query) {
        return Result.ok(userService.page(query));
    }

    @PostMapping
    public Result<Void> create(@RequestBody UserSaveDTO dto) {
        userService.create(dto);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@RequestBody UserSaveDTO dto) {
        userService.update(dto);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.changeStatus(id, status);
        return Result.ok();
    }

    @GetMapping("/{id}/projects")
    public Result<List<ProjectGrantDTO>> grants(@PathVariable Long id) {
        return Result.ok(userService.grants(id));
    }

    @PutMapping("/{id}/projects")
    public Result<Void> saveGrants(@PathVariable Long id, @RequestBody GrantRequest request) {
        request.setUserId(id);
        userService.saveGrants(request);
        return Result.ok();
    }

    @GetMapping("/stats")
    public Result<Long> stats() {
        return Result.ok(userService.countUsers());
    }
}
