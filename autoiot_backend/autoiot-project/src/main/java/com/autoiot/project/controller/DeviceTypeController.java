package com.autoiot.project.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.autoiot.common.Result;
import com.autoiot.project.domain.DeviceTypeSaveDTO;
import com.autoiot.project.domain.DeviceTypeVO;
import com.autoiot.project.service.DeviceTypeService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/project/device-type")
@RequiredArgsConstructor
public class DeviceTypeController {

    private final DeviceTypeService deviceTypeService;

    @GetMapping("/options")
    public Result<List<DeviceTypeVO>> options() {
        return Result.ok(deviceTypeService.options());
    }

    @PostMapping
    public Result<Void> create(@RequestBody @Valid DeviceTypeSaveDTO dto) {
        deviceTypeService.create(dto.getDeviceTypeName());
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid DeviceTypeSaveDTO dto) {
        deviceTypeService.update(id, dto.getDeviceTypeName());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceTypeService.delete(id);
        return Result.ok();
    }
}
