package com.autoiot.system.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.autoiot.common.BusinessException;
import com.autoiot.common.Result;
import com.autoiot.common.ResultCode;
import com.autoiot.system.domain.DictItemVO;
import com.autoiot.system.service.DictService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/system/dict")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @GetMapping("/items")
    public Result<List<DictItemVO>> items(@RequestParam String dictType) {
        if (!"project_status".equals(dictType)
                && !"device_status".equals(dictType)
                && !"project_role".equals(dictType)
                && !"device_warning_type".equals(dictType)) {
            throw new BusinessException(ResultCode.DICT_NOT_FOUND, "字典类型不存在");
        }
        return Result.ok(dictService.items(dictType));
    }
}
