package com.autoiot.system.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autoiot.common.BusinessException;
import com.autoiot.common.PageBounds;
import com.autoiot.common.ResultCode;
import com.autoiot.common.UserAuthDTO;
import com.autoiot.common.UserContext;
import com.autoiot.system.domain.GrantRequest;
import com.autoiot.system.domain.ProjectGrantDTO;
import com.autoiot.system.domain.UserOptionVO;
import com.autoiot.system.domain.UserQueryDTO;
import com.autoiot.system.domain.UserSaveDTO;
import com.autoiot.system.domain.UserVO;
import com.autoiot.system.entity.AuProjectUser;
import com.autoiot.system.entity.AuUser;
import com.autoiot.system.mapper.AuProjectUserMapper;
import com.autoiot.system.mapper.AuProjectLeaderMapper;
import com.autoiot.system.mapper.AuUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String PHONE_PATTERN = "^(1[3-9]\\d{9}|0\\d{2,3}-?\\d{7,8})$";

    private final AuUserMapper userMapper;
    private final AuProjectUserMapper projectUserMapper;
    private final AuProjectLeaderMapper projectLeaderMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserTokenRevocationService tokenRevocationService;

    public IPage<UserVO> page(UserQueryDTO query) {
        int pageNum = PageBounds.pageNum(query.getPageNum());
        int pageSize = PageBounds.pageSize(query.getPageSize());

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
        String userName = trimToEmpty(dto.getUserName());
        if (userName.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "登录名不能为空");
        }
        if (!hasText(dto.getPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "密码不能为空");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "两次输入的密码不一致");
        }
        if (!isValidPassword(dto.getPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "密码需包含字母、数字和符号，长度为7到72个字节");
        }
        validatePhone(dto.getPhone());
        if (existsUserName(userName, null)) {
            throw new BusinessException(ResultCode.USER_EXISTS, "登录名已存在");
        }
        dto.setUserName(userName);
        normalizeOptionalFields(dto);

        AuUser user = new AuUser();
        copyCommon(dto, user);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setIsAdmin(dto.getIsAdmin() == null ? 0 : dto.getIsAdmin());
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        Long operatorId = UserContext.getUserIdOrNull();
        if (operatorId != null) {
            user.setCreatedBy(operatorId);
            user.setUpdatedBy(operatorId);
        }
        userMapper.insert(user);
        saveUserProjects(user.getId(), dto.getProjectIds());
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(UserSaveDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户ID不能为空");
        }
        String userName = trimToEmpty(dto.getUserName());
        if (userName.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "登录名不能为空");
        }
        if (hasText(dto.getPassword())) {
            if (!dto.getPassword().equals(dto.getConfirmPassword())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "两次输入的密码不一致");
            }
            if (!isValidPassword(dto.getPassword())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "密码需包含字母、数字和符号，长度为7到72个字节");
            }
        }
        validatePhone(dto.getPhone());
        if (existsUserName(userName, dto.getId())) {
            throw new BusinessException(ResultCode.USER_EXISTS, "登录名已存在");
        }
        dto.setUserName(userName);
        normalizeOptionalFields(dto);

        AuUser existing = userMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        int desiredAdmin = dto.getIsAdmin() == null ? existing.getIsAdmin() : dto.getIsAdmin();
        int desiredStatus = dto.getStatus() == null ? existing.getStatus() : dto.getStatus();
        ensureAdminContinuity(existing, desiredAdmin, desiredStatus);
        if (dto.getNickName() == null && isProjectLeader(dto.getId())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "项目负责人的昵称不能为空");
        }

        AuUser user = new AuUser();
        user.setId(dto.getId());
        copyCommon(dto, user);
        if (hasText(dto.getPassword())) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        Long operatorId = UserContext.getUserIdOrNull();
        if (operatorId != null) {
            user.setUpdatedBy(operatorId);
        }
        if (userMapper.updateById(user) != 1) {
            throw new BusinessException(ResultCode.FAIL, "用户信息更新失败，请重试");
        }
        if (!Objects.equals(existing.getNickName(), dto.getNickName())) {
            projectLeaderMapper.updateLeaderName(dto.getId(), dto.getNickName(), operatorId);
        }
        updateUserProjects(dto.getId(), dto.getProjectIds());
        if (!Objects.equals(existing.getUserName(), userName)
                || !Objects.equals(existing.getIsAdmin(), desiredAdmin)
                || !Objects.equals(existing.getStatus(), desiredStatus)
                || hasText(dto.getPassword())) {
            tokenRevocationService.revoke(dto.getId());
        }
    }

    public boolean existsUserName(String userName, Long excludeId) {
        String value = trimToEmpty(userName);
        if (value.isEmpty()) {
            return false;
        }
        LambdaQueryWrapper<AuUser> wrapper = new LambdaQueryWrapper<AuUser>()
                .eq(AuUser::getUserName, value);
        if (excludeId != null) {
            wrapper.ne(AuUser::getId, excludeId);
        }
        return userMapper.selectCount(wrapper) > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AuUser existing = userMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (Objects.equals(UserContext.getUserIdOrNull(), id)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "不能删除当前登录账号");
        }
        ensureNotLastActiveAdmin(existing, 0, 0);
        Long leaderCount = projectUserMapper.selectCount(new LambdaQueryWrapper<AuProjectUser>()
                .eq(AuProjectUser::getUserId, id)
                .eq(AuProjectUser::getProjectRole, 1));
        if (leaderCount != null && leaderCount > 0) {
            throw new BusinessException(ResultCode.PROJECT_HAS_REFERENCES, "该用户仍是项目负责人，请先转移负责人");
        }
        // AuUser.isDeleted 标注了 @TableLogic，deleteById 会执行逻辑删除（is_deleted=1）
        userMapper.deleteById(id);
        projectUserMapper.deleteByUserIdPhysically(id);
        tokenRevocationService.revoke(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "状态只能是0或1");
        }
        AuUser existing = userMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (status == 0 && Objects.equals(UserContext.getUserIdOrNull(), id)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "不能停用当前登录账号");
        }
        ensureNotLastActiveAdmin(existing, existing.getIsAdmin(), status);
        AuUser user = new AuUser();
        user.setId(id);
        user.setStatus(status);
        if (userMapper.updateById(user) != 1) {
            throw new BusinessException(ResultCode.FAIL, "账号状态更新失败，请重试");
        }
        tokenRevocationService.revoke(id);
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

    public List<UserOptionVO> listUserOptions(String keyword) {
        LambdaQueryWrapper<AuUser> wrapper = new LambdaQueryWrapper<AuUser>()
                .eq(AuUser::getStatus, 1)
                .and(hasText(keyword), w -> w.like(AuUser::getNickName, keyword)
                        .or().like(AuUser::getPhone, keyword))
                .orderByAsc(AuUser::getNickName);
        return userMapper.selectList(wrapper).stream().map(user -> {
            UserOptionVO vo = new UserOptionVO();
            vo.setId(user.getId());
            vo.setNickName(user.getNickName());
            vo.setPhone(user.getPhone());
            vo.setLabel((user.getNickName() == null ? "" : user.getNickName()) + " - "
                    + (user.getPhone() == null ? "" : user.getPhone()));
            return vo;
        }).toList();
    }

    private void saveUserProjects(Long userId, List<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return;
        }
        projectIds.stream().filter(Objects::nonNull).distinct().forEach(projectId -> {
            AuProjectUser relation = new AuProjectUser();
            relation.setUserId(userId);
            relation.setProjectId(projectId);
            relation.setProjectRole(3);
            projectUserMapper.insert(relation);
        });
    }

    private void updateUserProjects(Long userId, List<Long> projectIds) {
        Set<Long> leaderProjectIds = projectUserMapper.selectList(new LambdaQueryWrapper<AuProjectUser>()
                        .eq(AuProjectUser::getUserId, userId)
                        .eq(AuProjectUser::getProjectRole, 1))
                .stream()
                .map(AuProjectUser::getProjectId)
                .collect(Collectors.toSet());
        projectUserMapper.deleteByUserIdAndRoleNotPhysically(userId, 1);
        if (projectIds != null) {
            saveUserProjects(userId, projectIds.stream()
                    .filter(projectId -> !leaderProjectIds.contains(projectId))
                    .toList());
        }
    }

    private boolean isProjectLeader(Long userId) {
        Long count = projectUserMapper.selectCount(new LambdaQueryWrapper<AuProjectUser>()
                .eq(AuProjectUser::getUserId, userId)
                .eq(AuProjectUser::getProjectRole, 1));
        return count != null && count > 0;
    }

    private void ensureAdminContinuity(AuUser existing, int desiredAdmin, int desiredStatus) {
        if (Objects.equals(UserContext.getUserIdOrNull(), existing.getId())
                && (desiredAdmin != 1 || desiredStatus != 1)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "不能停用或移除当前登录账号的管理员身份");
        }
        if (desiredAdmin == 1 && desiredStatus == 1) {
            return;
        }
        ensureNotLastActiveAdmin(existing, desiredAdmin, desiredStatus);
    }

    private void ensureNotLastActiveAdmin(AuUser existing, int desiredAdmin, int desiredStatus) {
        if (!Objects.equals(existing.getIsAdmin(), 1) || !Objects.equals(existing.getStatus(), 1)) {
            return;
        }
        if (desiredAdmin == 1 && desiredStatus == 1) {
            return;
        }
        Long otherAdmins = userMapper.selectCount(new LambdaQueryWrapper<AuUser>()
                .eq(AuUser::getIsAdmin, 1)
                .eq(AuUser::getStatus, 1)
                .ne(AuUser::getId, existing.getId()));
        if (otherAdmins == null || otherAdmins == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN, "系统必须至少保留一个启用管理员");
        }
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

    private void validatePhone(String phone) {
        if (hasText(phone) && !phone.matches(PHONE_PATTERN)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "电话格式不正确");
        }
    }

    private boolean isValidPassword(String password) {
        return password.length() > 6
                && password.getBytes(StandardCharsets.UTF_8).length <= 72
                && password.matches(".*[A-Za-z].*")
                && password.matches(".*\\d.*")
                && password.matches(".*[^A-Za-z0-9].*");
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private void normalizeOptionalFields(UserSaveDTO dto) {
        dto.setNickName(trimToNull(dto.getNickName()));
        dto.setPhone(trimToNull(dto.getPhone()));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
