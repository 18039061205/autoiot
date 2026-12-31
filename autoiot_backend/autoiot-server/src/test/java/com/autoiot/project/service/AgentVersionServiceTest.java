package com.autoiot.project.service;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import com.autoiot.project.mapper.*;
import com.autoiot.project.domain.*;
import com.autoiot.project.entity.*;
import com.autoiot.common.*;

@ExtendWith(MockitoExtension.class)
class AgentVersionServiceTest {
    @Mock AuAgentVersionMapper mapper;
    @Mock AuDeviceTypeMapper types;
    @Mock ProjectSupport support;
    @InjectMocks AgentVersionService service;

    AgentVersionSaveDTO dto(String version, List<String> ids) {
        var dto = new AgentVersionSaveDTO();
        dto.setVersion(version); dto.setDeviceTypeIds(ids);
        dto.setUrl("https://example.com/agent.jar");
        return dto;
    }
    @Test void updatesClearRemarkAndMaintainVersionLock() {
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(
                        new com.baomidou.mybatisplus.core.MybatisConfiguration(), ""),
                AuAgentVersion.class);
        var type = new AuDeviceType(); type.setId(1L);
        when(types.lockById(1L)).thenReturn(type);
        var existing = new AuAgentVersion(); existing.setId(10L);
        existing.setVersion("1.0.0"); existing.setDeviceType("[]"); existing.setRemark("old");
        when(mapper.lockAll()).thenReturn(List.of(existing));
        when(mapper.update(any(AuAgentVersion.class), any())).thenReturn(1);
        var input = dto("1.0.0", List.of("1")); input.setRemark("");
        service.update(10L, input);
        assertNull(existing.getRemark());
        verify(mapper).update(any(AuAgentVersion.class), any());
    }
    @Test void rejectsMissingTypes() {
        assertThrows(BusinessException.class, () -> service.create(dto("1.0.0", List.of("1"))));
        verify(mapper, never()).insert(any(AuAgentVersion.class));
    }
    @Test void rejectsNonAdmin() {
        doThrow(new BusinessException(ResultCode.FORBIDDEN, "无权限")).when(support).requireAdmin();
        assertThrows(BusinessException.class, () -> service.create(dto("1.0.0", List.of("1"))));
        verifyNoInteractions(mapper, types);
    }
    @Test void rejectsInvalidVersionUrlAndTypes() {
        assertThrows(BusinessException.class, () -> service.create(dto("01.0.0", List.of("1"))));
        var bad = dto("1.0.0", List.of("1")); bad.setUrl("javascript:alert(1)");
        assertThrows(BusinessException.class, () -> service.create(bad));
        assertThrows(BusinessException.class, () -> service.create(dto("1.0.0", List.of())));
    }
    @Test void allowsDisjointTypesButRejectsOverlap() throws Exception {
        var type = new AuDeviceType(); type.setId(9007199254740993L);
        when(types.lockById(9007199254740993L)).thenReturn(type);
        when(mapper.lockAll()).thenReturn(List.of());
        service.create(dto("1.0.0", List.of("9007199254740993")));
        var existing = new AuAgentVersion(); existing.setId(1L);
        existing.setVersion("1.0.0"); existing.setDeviceType(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(List.of("9007199254740993")));
        when(mapper.lockAll()).thenReturn(List.of(existing));
        assertThrows(BusinessException.class, () -> service.create(dto("1.0.0", List.of("9007199254740993"))));
    }
}
