package com.autoiot.project.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.autoiot.common.BusinessException;
import com.autoiot.common.ResultCode;
import com.autoiot.common.UserContext;
import com.autoiot.project.entity.AuDictItem;
import com.autoiot.project.entity.AuProjectUser;
import com.autoiot.project.mapper.AuDictItemMapper;
import com.autoiot.project.mapper.AuProjectUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProjectSupport {

    private final AuProjectUserMapper projectUserMapper;
    private final AuDictItemMapper dictItemMapper;

    public boolean isAdmin() {
        return UserContext.isAdmin();
    }

    public Long currentUserId() {
        Long userId = UserContext.getUserIdOrNull();
        if (userId == null) {
            throw new BusinessException(ResultCode.FORBIDDEN, "未获取到当前登录用户");
        }
        return userId;
    }

    public void requireAdmin() {
        if (!isAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅管理员可执行此操作");
        }
    }

    public boolean isProjectLeader() {
        if (isAdmin()) {
            return false;
        }
        Long count = projectUserMapper.selectCount(new LambdaQueryWrapper<AuProjectUser>()
                .eq(AuProjectUser::getUserId, currentUserId())
                .eq(AuProjectUser::getProjectRole, 1));
        return count != null && count > 0;
    }

    public List<Long> accessibleProjectIds() {
        if (isAdmin()) {
            return null;
        }
        return projectUserMapper.selectList(new LambdaQueryWrapper<AuProjectUser>()
                        .eq(AuProjectUser::getUserId, currentUserId()))
                .stream()
                .map(AuProjectUser::getProjectId)
                .toList();
    }

    public void requireProjectAccess(Long projectId) {
        if (projectId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "项目ID不能为空");
        }
        if (isAdmin()) {
            return;
        }
        Long count = projectUserMapper.selectCount(new LambdaQueryWrapper<AuProjectUser>()
                .eq(AuProjectUser::getProjectId, projectId)
                .eq(AuProjectUser::getUserId, currentUserId()));
        if (count == null || count == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权访问该项目");
        }
    }

    public void requireProjectLeader(Long projectId) {
        if (projectId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "项目ID不能为空");
        }
        if (isAdmin()) {
            return;
        }
        Long count = projectUserMapper.selectCount(new LambdaQueryWrapper<AuProjectUser>()
                .eq(AuProjectUser::getProjectId, projectId)
                .eq(AuProjectUser::getUserId, currentUserId())
                .eq(AuProjectUser::getProjectRole, 1));
        if (count == null || count == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅项目负责人可执行此操作");
        }
    }

    public boolean hasDictCode(String dictType, Integer dictCode) {
        if (dictCode == null) {
            return false;
        }
        Long count = dictItemMapper.selectCount(new LambdaQueryWrapper<AuDictItem>()
                .eq(AuDictItem::getDictType, dictType)
                .eq(AuDictItem::getDictCode, dictCode)
                .eq(AuDictItem::getStatus, 1));
        return count != null && count > 0;
    }

    public String dictName(String dictType, Integer dictCode) {
        if (dictCode == null) {
            return "";
        }
        AuDictItem item = dictItemMapper.selectOne(new LambdaQueryWrapper<AuDictItem>()
                .eq(AuDictItem::getDictType, dictType)
                .eq(AuDictItem::getDictCode, dictCode)
                .eq(AuDictItem::getStatus, 1)
                .last("limit 1"));
        return item == null ? "" : item.getDictName();
    }

    public void validateDictCode(String dictType, Integer dictCode, String message) {
        if (!hasDictCode(dictType, dictCode)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, message);
        }
    }
}
