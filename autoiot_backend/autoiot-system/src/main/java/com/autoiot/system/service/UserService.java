package com.autoiot.system.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autoiot.common.BusinessException;
import com.autoiot.common.ResultCode;
import com.autoiot.common.UserAuthDTO;
import com.autoiot.system.domain.GrantRequest;
import com.autoiot.system.domain.ProjectGrantDTO;
import com.autoiot.system.domain.UserQueryDTO;
import com.autoiot.system.domain.UserSaveDTO;
import com.autoiot.system.domain.UserVO;
import com.autoiot.system.entity.AuProjectUser;
import com.autoiot.system.entity.AuUser;
import com.autoiot.system.mapper.AuProjectUserMapper;
import com.autoiot.system.mapper.AuUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final AuUserMapper userMapper;
    private final AuProjectUserMapper projectUserMapper;
    private final PasswordEncoder passwordEncoder;

    public IPage<UserVO> page(UserQueryDTO query) {
        int pageNum = query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
        int pageSize = query.getPageSize() == null || query.getPageSize() < 1 ? 10 : query.getPageSize();

        LambdaQueryWrapper<AuUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(hasText(query.getUserName()), AuUser::getUserName, query.getUserName())
                .like(hasText(query.getNickName()), AuUser::getNickName, query.getNickName())
                .like(hasText(query.getPhone()), AuUser::getPhone, query.getPhone())
                .orderByDesc(AuUser::getCreatedTime);

        IPage<AuUser> source = userMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        Page<UserVO> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(source.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void create(UserSaveDTO dto) {
        if (!hasText(dto.getUserName())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "登录名不能为空");
        }
        if (!hasText(dto.getPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "密码不能为空");
        }
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<AuUser>()
                .eq(AuUser::getUserName, dto.getUserName()));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.USER_EXISTS, "登录名已存在");
        }

        AuUser user = new AuUser();
        copyCommon(dto, user);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setIsAdmin(dto.getIsAdmin() == null ? 0 : dto.getIsAdmin());
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        userMapper.insert(user);
    }

    public void update(UserSaveDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户ID不能为空");
        }
        if (hasText(dto.getUserName())) {
            Long count = userMapper.selectCount(new LambdaQueryWrapper<AuUser>()
                    .eq(AuUser::getUserName, dto.getUserName())
                    .ne(AuUser::getId, dto.getId()));
            if (count != null && count > 0) {
                throw new BusinessException(ResultCode.USER_EXISTS, "登录名已存在");
            }
        }
        AuUser user = new AuUser();
        user.setId(dto.getId());
        copyCommon(dto, user);
        if (hasText(dto.getPassword())) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        userMapper.updateById(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        userMapper.deleteById(id);
        projectUserMapper.deleteByUserIdPhysically(id);
    }

    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "状态只能是0或1");
        }
        AuUser user = new AuUser();
        user.setId(id);
        user.setStatus(status);
        userMapper.updateById(user);
    }

    public List<ProjectGrantDTO> grants(Long userId) {
        return projectUserMapper.selectList(new LambdaQueryWrapper<AuProjectUser>()
                        .eq(AuProjectUser::getUserId, userId)
                        .orderByAsc(AuProjectUser::getProjectId))
                .stream()
                .map(grant -> {
                    ProjectGrantDTO dto = new ProjectGrantDTO();
                    dto.setProjectId(grant.getProjectId());
                    dto.setProjectRole(grant.getProjectRole());
                    return dto;
                })
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveGrants(GrantRequest request) {
        if (request.getUserId() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户ID不能为空");
        }
        Long userId = request.getUserId();
        projectUserMapper.deleteByUserIdPhysically(userId);

        if (request.getProjects() == null) {
            return;
        }
        for (ProjectGrantDTO item : request.getProjects()) {
            if (item.getProjectId() == null) {
                continue;
            }
            AuProjectUser grant = new AuProjectUser();
            grant.setUserId(userId);
            grant.setProjectId(item.getProjectId());
            grant.setProjectRole(item.getProjectRole() == null ? 2 : item.getProjectRole());
            projectUserMapper.insert(grant);
        }
    }

    public UserAuthDTO getByUserName(String userName) {
        AuUser user = userMapper.selectOne(new LambdaQueryWrapper<AuUser>()
                .eq(AuUser::getUserName, userName)
                .last("limit 1"));
        if (user == null) {
            return null;
        }
        UserAuthDTO dto = new UserAuthDTO();
        dto.setId(user.getId());
        dto.setUserName(user.getUserName());
        dto.setPassword(user.getPassword());
        dto.setIsAdmin(user.getIsAdmin());
        dto.setStatus(user.getStatus());
        dto.setIsDeleted(user.getIsDeleted());
        return dto;
    }

    public Long countUsers() {
        return userMapper.selectCount(new LambdaQueryWrapper<AuUser>());
    }

    private UserVO toVO(AuUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUserName(user.getUserName());
        vo.setNickName(user.getNickName());
        vo.setPhone(user.getPhone());
        vo.setBirthday(user.getBirthday());
        vo.setIsAdmin(user.getIsAdmin());
        vo.setStatus(user.getStatus());
        vo.setCreatedTime(user.getCreatedTime());
        return vo;
    }

    private void copyCommon(UserSaveDTO dto, AuUser user) {
        user.setUserName(dto.getUserName());
        user.setNickName(dto.getNickName());
        user.setPhone(dto.getPhone());
        user.setBirthday(dto.getBirthday());
        if (dto.getIsAdmin() != null) {
            user.setIsAdmin(dto.getIsAdmin());
        }
        if (dto.getStatus() != null) {
            user.setStatus(dto.getStatus());
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
