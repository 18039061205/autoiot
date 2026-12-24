package com.autoiot.project.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autoiot.common.BusinessException;
import com.autoiot.common.ResultCode;
import com.autoiot.project.domain.ProjectQueryDTO;
import com.autoiot.project.entity.AuProject;
import com.autoiot.project.mapper.AuDeviceMapper;
import com.autoiot.project.mapper.AuProjectMapper;
import com.autoiot.project.mapper.AuProjectUserMapper;
import com.autoiot.project.mapper.AuUserMapper;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private AuProjectMapper projectMapper;
    @Mock
    private AuProjectUserMapper projectUserMapper;
    @Mock
    private AuUserMapper userMapper;
    @Mock
    private AuDeviceMapper deviceMapper;
    @Mock
    private ProjectSupport support;

    @InjectMocks
    private ProjectService projectService;

    @Test
    void pageShouldNotExposeProjectsToUserWithoutMembership() {
        ProjectQueryDTO query = new ProjectQueryDTO();
        query.setPageNum(1);
        query.setPageSize(10);
        when(support.isAdmin()).thenReturn(false);
        when(support.accessibleProjectIds()).thenReturn(Collections.emptyList());

        var result = projectService.page(query);

        assertEquals(0, result.getTotal());
        verify(projectMapper, never()).selectPage(any(), any());
    }

    @Test
    void deleteShouldRemoveProjectMembersWhenNoDeviceReferencesExist() {
        AuProject project = new AuProject();
        project.setId(10L);
        when(projectMapper.selectById(10L)).thenReturn(project);
        when(deviceMapper.selectCount(any())).thenReturn(0L);

        projectService.delete(10L);

        verify(projectUserMapper).deleteByProjectIdPhysically(10L);
        verify(projectMapper).deleteById(10L);
    }

    @Test
    void deleteShouldRejectProjectWithDevices() {
        AuProject project = new AuProject();
        project.setId(10L);
        when(projectMapper.selectById(10L)).thenReturn(project);
        when(deviceMapper.selectCount(any())).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class, () -> projectService.delete(10L));

        assertEquals(ResultCode.PROJECT_HAS_REFERENCES, exception.getCode());
        verify(projectUserMapper, never()).deleteByProjectIdPhysically(10L);
        verify(projectMapper, never()).deleteById(10L);
    }
}
