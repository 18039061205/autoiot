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

import com.autoiot.common.BusinessException;
import com.autoiot.common.Result;
import com.autoiot.common.ResultCode;
import com.autoiot.common.UserContext;
import com.autoiot.system.domain.ProjectGrantDTO;
import com.autoiot.system.domain.UserOptionVO;
import com.autoiot.system.domain.UserQueryDTO;
import com.autoiot.system.domain.UserSaveDTO;
import com.autoiot.system.domain.UserVO;
import com.autoiot.system.service.UserService;
import com.baomidou.mybatisplus.core.metadata.IPage;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/system/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/page")
    public Result<IPage<UserVO>> page(@Valid UserQueryDTO query) {
        requireAdmin();
        return Result.ok(userService.page(query));
    }

    @GetMapping("/options")
    public Result<List<UserOptionVO>> options(@RequestParam(required = false) String keyword) {
        requireAdmin();
        return Result.ok(userService.listUserOptions(keyword));
    }

    @GetMapping("/check-name")
    public Result<Boolean> checkName(@RequestParam String userName,
                                     @RequestParam(required = false) Long id) {
        requireAdmin();
        return Result.ok(!userService.existsUserName(userName, id));
    }

    @PostMapping
    public Result<Void> create(@RequestBody @Valid UserSaveDTO dto) {
        requireAdmin();
        userService.create(dto);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@RequestBody @Valid UserSaveDTO dto) {
        requireAdmin();
        userService.update(dto);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        requireAdmin();
        userService.delete(id);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        requireAdmin();
        userService.changeStatus(id, status);
        return Result.ok();
    }

    @GetMapping("/{id}/projects")
    public Result<List<ProjectGrantDTO>> grants(@PathVariable Long id) {
        requireAdmin();
        return Result.ok(userService.grants(id));
    }

    @GetMapping("/stats")
    public Result<Long> stats() {
        requireAdmin();
        return Result.ok(userService.countUsers());
    }

    private void requireAdmin() {
        if (!UserContext.isAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅管理员可操作用户管理");
        }
    }
}
