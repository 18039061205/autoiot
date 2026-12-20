package com.autoiot.project.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autoiot.common.BusinessException;
import com.autoiot.common.PageBounds;
import com.autoiot.common.ResultCode;
import com.autoiot.project.domain.ProjectOptionVO;
import com.autoiot.project.domain.ProjectQueryDTO;
import com.autoiot.project.domain.ProjectSaveDTO;
import com.autoiot.project.domain.ProjectVO;
import com.autoiot.project.domain.UserProjectVO;
import com.autoiot.project.entity.AuDevice;
import com.autoiot.project.entity.AuProject;
import com.autoiot.project.entity.AuProjectUser;
import com.autoiot.project.entity.AuUser;
import com.autoiot.project.mapper.AuDeviceMapper;
import com.autoiot.project.mapper.AuProjectMapper;
import com.autoiot.project.mapper.AuProjectUserMapper;
import com.autoiot.project.mapper.AuUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private static final String PROJECT_STATUS = "project_status";

    private final AuProjectMapper projectMapper;
    private final AuProjectUserMapper projectUserMapper;
    private final AuUserMapper userMapper;
    private final AuDeviceMapper deviceMapper;
    private final ProjectSupport support;

    public IPage<ProjectVO> page(ProjectQueryDTO query) {
        int pageNum = PageBounds.pageNum(query.getPageNum());
        int pageSize = PageBounds.pageSize(query.getPageSize());
        List<Long> accessibleIds = null;
        if (!support.isAdmin()) {
            accessibleIds = support.accessibleProjectIds();
            if (accessibleIds.isEmpty()) {
                return new Page<>(pageNum, pageSize);
            }
        }

        LambdaQueryWrapper<AuProject> wrapper = new LambdaQueryWrapper<AuProject>()
                .like(hasText(query.getProjectName()), AuProject::getProjectName, query.getProjectName())
                .eq(query.getProjectStatus() != null, AuProject::getProjectStatus, query.getProjectStatus())
                .in(accessibleIds != null, AuProject::getId, accessibleIds)
                .orderByDesc(AuProject::getCreatedTime);

        IPage<AuProject> source = projectMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        Page<ProjectVO> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(source.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    public List<ProjectOptionVO> options(String keyword) {
        List<Long> accessibleIds = support.accessibleProjectIds();
        if (accessibleIds != null && accessibleIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Integer> roleMap = Collections.emptyMap();
        if (!support.isAdmin()) {
            roleMap = projectUserMapper.selectList(new LambdaQueryWrapper<AuProjectUser>()
                            .eq(AuProjectUser::getUserId, support.currentUserId()))
                    .stream()
                    .collect(Collectors.toMap(AuProjectUser::getProjectId,
                            AuProjectUser::getProjectRole, (a, b) -> a));
        }
        final Map<Long, Integer> roles = roleMap;
        return projectMapper.selectList(new LambdaQueryWrapper<AuProject>()
                        .like(hasText(keyword), AuProject::getProjectName, keyword)
                        .in(accessibleIds != null, AuProject::getId, accessibleIds)
                        .orderByAsc(AuProject::getProjectName))
                .stream()
                .map(project -> {
                    ProjectOptionVO vo = new ProjectOptionVO();
                    vo.setId(project.getId());
                    vo.setProjectName(project.getProjectName());
                    vo.setProjectRole(roles.get(project.getId()));
                    return vo;
                })
                .toList();
    }

    public ProjectVO detail(Long id) {
        support.requireProjectAccess(id);
        AuProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND, "项目不存在");
        }
        return toVO(project);
    }

    @Transactional(rollbackFor = Exception.class)
    public void create(ProjectSaveDTO dto) {
        support.requireAdmin();
        validate(dto);
        AuUser leader = findActiveUser(dto.getProjectUserId());

        AuProject project = new AuProject();
        apply(dto, project);
        project.setProjectUserName(leader.getNickName());
        projectMapper.insert(project);

        AuProjectUser relation = new AuProjectUser();
        relation.setProjectId(project.getId());
        relation.setUserId(leader.getId());
        relation.setProjectRole(1);
        projectUserMapper.insert(relation);
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ProjectSaveDTO dto) {
        support.requireProjectLeader(id);
        AuProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND, "项目不存在");
        }
        if (!support.isAdmin()) {
            dto.setProjectName(project.getProjectName());
            dto.setProjectAddr(project.getProjectAddr());
            dto.setProjectStartTime(project.getProjectStartTime());
            dto.setProjectUserId(project.getProjectUserId());
        }
        if (!hasText(dto.getProjectName()) || !dto.getProjectName().trim().equals(project.getProjectName())) {
            throw new BusinessException(ResultCode.PROJECT_NAME_LOCKED, "项目名称不可修改");
        }
        validate(dto);
        AuUser leader = findActiveUser(dto.getProjectUserId());

        Long oldLeaderId = project.getProjectUserId();
        boolean leaderChanged = !oldLeaderId.equals(dto.getProjectUserId());

        apply(dto, project);
        project.setProjectUserName(leader.getNickName());
        projectMapper.updateById(project);
        // updateById 忽略 null 字段，描述/地址允许清空时需显式置空
        if (dto.getProjectDescription() == null || dto.getProjectAddr() == null) {
            projectMapper.update(new AuProject(), new LambdaUpdateWrapper<AuProject>()
                    .eq(AuProject::getId, id)
                    .set(dto.getProjectDescription() == null, AuProject::getProjectDescription, null)
                    .set(dto.getProjectAddr() == null, AuProject::getProjectAddr, null));
        }

        if (leaderChanged) {
            AuProjectUser oldLeader = findRelation(id, oldLeaderId);
            if (oldLeader != null) {
                oldLeader.setProjectRole(3);
                projectUserMapper.updateById(oldLeader);
            }
        }

        AuProjectUser newLeader = findRelation(id, leader.getId());
        if (newLeader == null) {
            newLeader = new AuProjectUser();
            newLeader.setProjectId(id);
            newLeader.setUserId(leader.getId());
            newLeader.setProjectRole(1);
            projectUserMapper.insert(newLeader);
        } else {
            newLeader.setProjectRole(1);
            projectUserMapper.updateById(newLeader);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        support.requireAdmin();
        AuProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND, "项目不存在");
        }
        Long deviceCount = deviceMapper.selectCount(new LambdaQueryWrapper<AuDevice>()
                .eq(AuDevice::getDeviceProjectId, id));
        if (deviceCount != null && deviceCount > 0) {
            throw new BusinessException(ResultCode.PROJECT_HAS_REFERENCES, "项目下仍有设备，请先解绑设备");
        }
        projectUserMapper.deleteByProjectIdPhysically(id);
        projectMapper.deleteById(id);
    }

    public List<UserProjectVO> users(Long projectId) {
        support.requireProjectAccess(projectId);
        List<AuProjectUser> relations = projectUserMapper.selectList(new LambdaQueryWrapper<AuProjectUser>()
                .eq(AuProjectUser::getProjectId, projectId)
                .orderByAsc(AuProjectUser::getProjectRole));
        if (relations.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> userIds = relations.stream().map(AuProjectUser::getUserId).toList();
        Map<Long, AuUser> users = userMapper.selectList(new LambdaQueryWrapper<AuUser>()
                        .in(AuUser::getId, userIds))
                .stream()
                .collect(Collectors.toMap(AuUser::getId, Function.identity(), (a, b) -> a));
        return relations.stream().map(relation -> {
            UserProjectVO vo = new UserProjectVO();
            vo.setUserId(relation.getUserId());
            vo.setProjectRole(relation.getProjectRole());
            AuUser user = users.get(relation.getUserId());
            if (user != null) {
                vo.setNickName(user.getNickName());
                vo.setPhone(user.getPhone());
            }
            return vo;
        }).toList();
    }

    private void validate(ProjectSaveDTO dto) {
        if (!hasText(dto.getProjectName())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "项目名称不能为空");
        }
        if (dto.getProjectStartTime() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "项目启动时间不能为空");
        }
        support.validateDictCode(PROJECT_STATUS, dto.getProjectStatus(), "项目状态无效");
        if (dto.getProjectUserId() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "项目负责人不能为空");
        }
    }

    private AuUser findActiveUser(Long userId) {
        AuUser user = userMapper.selectOne(new LambdaQueryWrapper<AuUser>()
                .eq(AuUser::getId, userId)
                .eq(AuUser::getStatus, 1)
                .last("limit 1"));
        if (user == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "项目负责人不存在或已停用");
        }
        if (!hasText(user.getNickName())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "项目负责人昵称不能为空");
        }
        return user;
    }

    private AuProjectUser findRelation(Long projectId, Long userId) {
        return projectUserMapper.selectOne(new LambdaQueryWrapper<AuProjectUser>()
                .eq(AuProjectUser::getProjectId, projectId)
                .eq(AuProjectUser::getUserId, userId)
                .last("limit 1"));
    }

    private void apply(ProjectSaveDTO dto, AuProject project) {
        project.setProjectName(dto.getProjectName().trim());
        project.setProjectDescription(dto.getProjectDescription());
        project.setProjectAddr(dto.getProjectAddr());
        project.setProjectStartTime(dto.getProjectStartTime());
        project.setProjectStatus(dto.getProjectStatus());
        project.setProjectUserId(dto.getProjectUserId());
    }

    private ProjectVO toVO(AuProject project) {
        ProjectVO vo = new ProjectVO();
        vo.setId(project.getId());
        vo.setProjectName(project.getProjectName());
        vo.setProjectDescription(project.getProjectDescription());
        vo.setProjectAddr(project.getProjectAddr());
        vo.setProjectStartTime(project.getProjectStartTime());
        vo.setProjectStatus(project.getProjectStatus());
        vo.setProjectStatusName(support.dictName(PROJECT_STATUS, project.getProjectStatus()));
        vo.setProjectUserId(project.getProjectUserId());
        vo.setProjectUserName(project.getProjectUserName());
        if (!support.isAdmin()) {
            AuProjectUser relation = findRelation(project.getId(), support.currentUserId());
            vo.setProjectRole(relation == null ? null : relation.getProjectRole());
        }
        vo.setCreatedTime(project.getCreatedTime());
        return vo;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
