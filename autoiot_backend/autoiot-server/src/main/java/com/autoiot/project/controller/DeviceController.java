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
import com.autoiot.project.domain.DeviceBindDTO;
import com.autoiot.project.domain.DeviceOptionVO;
import com.autoiot.project.domain.DeviceQueryDTO;
import com.autoiot.project.domain.DeviceSaveDTO;
import com.autoiot.project.domain.DeviceStatusDTO;
import com.autoiot.project.domain.DeviceUpdateDTO;
import com.autoiot.project.domain.DeviceVO;
import com.autoiot.project.service.DeviceService;
import com.baomidou.mybatisplus.core.metadata.IPage;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/project/device")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @GetMapping("/page")
    public Result<IPage<DeviceVO>> page(@Valid DeviceQueryDTO query) {
        return Result.ok(deviceService.page(query));
    }

    @GetMapping("/unbound/options")
    public Result<List<DeviceOptionVO>> unboundOptions() {
        return Result.ok(deviceService.unboundOptions());
    }

    @GetMapping("/{id}/bandwidth")
    public Result<List<com.autoiot.project.domain.DeviceBandwidthVO>> bandwidth(
            @PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestParam(required = false)
            @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
            java.time.LocalDate date) {
        return Result.ok(deviceService.bandwidth(id, date));
    }

    @GetMapping("/{id}")
    public Result<DeviceVO> detail(@PathVariable Long id) {
        return Result.ok(deviceService.detail(id));
    }

    @PostMapping
    public Result<Void> create(@RequestBody @Valid DeviceSaveDTO dto) {
        deviceService.create(dto);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid DeviceUpdateDTO dto) {
        deviceService.update(id, dto);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestBody @Valid DeviceStatusDTO dto) {
        deviceService.changeStatus(id, dto);
        return Result.ok();
    }

    @PutMapping("/{id}/bind")
    public Result<Void> bind(@PathVariable Long id, @RequestBody @Valid DeviceBindDTO dto) {
        deviceService.bind(id, dto);
        return Result.ok();
    }

    @PutMapping("/{id}/unbind")
    public Result<Void> unbind(@PathVariable Long id) {
        deviceService.unbind(id);
        return Result.ok();
    }
}
