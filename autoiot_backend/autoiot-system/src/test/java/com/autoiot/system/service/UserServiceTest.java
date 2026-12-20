package com.autoiot.system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.autoiot.common.BaseEntity;
import com.autoiot.common.BusinessException;
import com.autoiot.common.ResultCode;
import com.autoiot.common.UserAuthDTO;
import com.autoiot.system.domain.UserSaveDTO;
import com.autoiot.system.entity.AuProjectUser;
import com.autoiot.system.entity.AuUser;
import com.autoiot.system.mapper.AuProjectUserMapper;
import com.autoiot.system.mapper.AuProjectLeaderMapper;
import com.autoiot.system.mapper.AuUserMapper;
import com.baomidou.mybatisplus.annotation.TableLogic;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private AuUserMapper userMapper;

    @Mock
    private AuProjectUserMapper projectUserMapper;

    @Mock
    private AuProjectLeaderMapper projectLeaderMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserTokenRevocationService tokenRevocationService;

    @InjectMocks
    private UserService userService;

    @BeforeEach
    void setUp() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-User-Id", "1001");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void createShouldFillOperatorAndDefaultsAndTrimUserName() {
        UserSaveDTO dto = validDto();
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("Abc@123")).thenReturn("encoded-password");

        userService.create(dto);

        ArgumentCaptor<AuUser> captor = ArgumentCaptor.forClass(AuUser.class);
        verify(userMapper).insert(captor.capture());
        AuUser saved = captor.getValue();
        assertEquals("testuser", saved.getUserName());
        assertEquals("encoded-password", saved.getPassword());
        assertEquals("测试用户", saved.getNickName());
        assertEquals("13800138000", saved.getPhone());
        assertEquals(1, saved.getIsAdmin());
        assertEquals(1, saved.getStatus());
        assertEquals(1001L, saved.getCreatedBy());
        assertEquals(1001L, saved.getUpdatedBy());
    }

    @Test
    void createShouldRejectBlankUserName() {
        UserSaveDTO dto = validDto();
        dto.setUserName("   ");

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.create(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).insert(any());
    }

    @Test
    void createShouldRejectBlankPassword() {
        UserSaveDTO dto = validDto();
        dto.setPassword("   ");
        dto.setConfirmPassword("   ");

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.create(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).insert(any());
    }

    @Test
    void createShouldRejectMismatchedConfirmPassword() {
        UserSaveDTO dto = validDto();
        dto.setConfirmPassword("Different@123");

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.create(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).insert(any());
    }

    @ParameterizedTest
    @ValueSource(strings = { "Abc@12", "123@4567", "Abc@defg", "Abc12345" })
    void createShouldRejectInvalidPassword(String password) {
        UserSaveDTO dto = validDto();
        dto.setPassword(password);
        dto.setConfirmPassword(password);

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.create(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).insert(any());
    }

    @ParameterizedTest
    @ValueSource(strings = { "12345", "23800138000", "1380013800", "abcdefghijk" })
    void createShouldRejectInvalidPhone(String phone) {
        UserSaveDTO dto = validDto();
        dto.setPhone(phone);

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.create(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).insert(any());
    }

    @ParameterizedTest
    @ValueSource(strings = { "13800138000", "010-12345678", "01012345678" })
    void createShouldAcceptValidPhone(String phone) {
        UserSaveDTO dto = validDto();
        dto.setPhone(phone);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("Abc@123")).thenReturn("encoded-password");

        userService.create(dto);

        ArgumentCaptor<AuUser> captor = ArgumentCaptor.forClass(AuUser.class);
        verify(userMapper).insert(captor.capture());
        assertEquals(phone, captor.getValue().getPhone());
    }

    @Test
    void createShouldAllowBlankPhone() {
        UserSaveDTO dto = validDto();
        dto.setPhone("  ");
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("Abc@123")).thenReturn("encoded-password");

        userService.create(dto);

        ArgumentCaptor<AuUser> captor = ArgumentCaptor.forClass(AuUser.class);
        verify(userMapper).insert(captor.capture());
        assertNull(captor.getValue().getPhone());
    }

    @Test
    void createShouldRejectDuplicateUserName() {
        when(userMapper.selectCount(any())).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.create(validDto()));

        assertEquals(ResultCode.USER_EXISTS, exception.getCode());
        verify(userMapper, never()).insert(any());
    }

    @Test
    void updateShouldUpdateFieldsAndTrackOperatorWithoutOverwritingCreator() {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        dto.setStatus(0);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.selectById(5L)).thenReturn(existingUser(5L, 0, 1));
        when(userMapper.updateById(any())).thenReturn(1);
        when(passwordEncoder.encode("Abc@123")).thenReturn("encoded-password");

        userService.update(dto);

        ArgumentCaptor<AuUser> captor = ArgumentCaptor.forClass(AuUser.class);
        verify(userMapper).updateById(captor.capture());
        AuUser updated = captor.getValue();
        assertEquals(5L, updated.getId());
        assertEquals("testuser", updated.getUserName());
        assertEquals("encoded-password", updated.getPassword());
        assertEquals("13800138000", updated.getPhone());
        assertEquals(1, updated.getIsAdmin());
        assertEquals(0, updated.getStatus());
        assertEquals(1001L, updated.getUpdatedBy());
        assertNull(updated.getCreatedBy());
        verify(userMapper, never()).insert(any());
        verify(tokenRevocationService).revoke(5L);
    }

    @Test
    void updateShouldKeepPasswordWhenNotProvided() {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        dto.setPassword(null);
        dto.setConfirmPassword(null);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.selectById(5L)).thenReturn(existingUser(5L, 0, 1));
        when(userMapper.updateById(any())).thenReturn(1);

        userService.update(dto);

        ArgumentCaptor<AuUser> captor = ArgumentCaptor.forClass(AuUser.class);
        verify(userMapper).updateById(captor.capture());
        assertNull(captor.getValue().getPassword());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void updateShouldRejectMissingId() {
        UserSaveDTO dto = validDto();
        dto.setId(null);

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.update(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).updateById(any());
    }

    @Test
    void updateShouldRejectBlankUserName() {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        dto.setUserName("  ");

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.update(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).updateById(any());
    }

    @Test
    void updateShouldRejectDuplicateUserName() {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        when(userMapper.selectCount(any())).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.update(dto));

        assertEquals(ResultCode.USER_EXISTS, exception.getCode());
        verify(userMapper, never()).updateById(any());
    }

    @Test
    void updateShouldRejectMismatchedConfirmPassword() {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        dto.setConfirmPassword("Different@123");

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.update(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).updateById(any());
    }

    @ParameterizedTest
    @ValueSource(strings = { "Abc@12", "123@4567", "Abc@defg", "Abc12345" })
    void updateShouldRejectInvalidPassword(String password) {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        dto.setPassword(password);
        dto.setConfirmPassword(password);

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.update(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).updateById(any());
    }

    @Test
    void updateShouldRejectInvalidPhone() {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        dto.setPhone("12345");

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.update(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).updateById(any());
    }

    @Test
    void updateShouldRejectPasswordOverBcryptByteLimit() {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        String password = "Aa1@" + "x".repeat(70);
        dto.setPassword(password);
        dto.setConfirmPassword(password);

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.update(dto));

        assertEquals(ResultCode.PARAM_ERROR, exception.getCode());
        verify(userMapper, never()).updateById(any());
    }

    @Test
    void updateShouldSyncLeaderNameSnapshot() {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        when(userMapper.selectCount(any())).thenReturn(0L);
        AuUser existing = existingUser(5L, 0, 1);
        existing.setNickName("旧昵称");
        when(userMapper.selectById(5L)).thenReturn(existing);
        when(userMapper.updateById(any())).thenReturn(1);
        when(passwordEncoder.encode("Abc@123")).thenReturn("encoded-password");

        userService.update(dto);

        verify(projectLeaderMapper).updateLeaderName(5L, "测试用户", 1001L);
    }

    @Test
    void deleteShouldUseLogicalDeleteAndRemoveProjectGrants() throws Exception {
        Field field = BaseEntity.class.getDeclaredField("isDeleted");
        assertTrue(field.isAnnotationPresent(TableLogic.class));
        when(userMapper.selectById(5L)).thenReturn(existingUser(5L, 0, 1));
        when(projectUserMapper.selectCount(any())).thenReturn(0L);

        userService.delete(5L);

        verify(userMapper).deleteById(5L);
        verify(projectUserMapper).deleteByUserIdPhysically(5L);
        verify(tokenRevocationService).revoke(5L);
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 1 })
    void changeStatusShouldSetEnabledFlag(Integer status) {
        when(userMapper.selectById(5L)).thenReturn(existingUser(5L, 0, 1));
        when(userMapper.updateById(any())).thenReturn(1);

        userService.changeStatus(5L, status);

        ArgumentCaptor<AuUser> captor = ArgumentCaptor.forClass(AuUser.class);
        verify(userMapper).updateById(captor.capture());
        assertEquals(5L, captor.getValue().getId());
        assertEquals(status, captor.getValue().getStatus());
        verify(tokenRevocationService).revoke(5L);
    }

    @Test
    void changeStatusShouldRejectInvalidStatus() {
        assertThrows(BusinessException.class, () -> userService.changeStatus(5L, 2));
        assertThrows(BusinessException.class, () -> userService.changeStatus(5L, null));

        verify(userMapper, never()).updateById(any());
    }

    @Test
    void updateShouldKeepLeaderRelationWhenProjectIdsIncludeLeaderProject() {
        UserSaveDTO dto = validDto();
        dto.setId(5L);
        dto.setProjectIds(List.of(10L));
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.selectById(5L)).thenReturn(existingUser(5L, 0, 1));
        when(userMapper.updateById(any())).thenReturn(1);
        when(passwordEncoder.encode("Abc@123")).thenReturn("encoded-password");
        AuProjectUser leader = new AuProjectUser();
        leader.setProjectId(10L);
        leader.setUserId(5L);
        leader.setProjectRole(1);
        when(projectUserMapper.selectList(any())).thenReturn(List.of(leader));

        userService.update(dto);

        verify(projectUserMapper).deleteByUserIdAndRoleNotPhysically(5L, 1);
        verify(projectUserMapper, never()).insert(any());
    }

    @Test
    void deleteShouldRejectProjectLeader() {
        when(userMapper.selectById(5L)).thenReturn(existingUser(5L, 0, 1));
        when(projectUserMapper.selectCount(any())).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.delete(5L));

        assertEquals(ResultCode.PROJECT_HAS_REFERENCES, exception.getCode());
        verify(userMapper, never()).deleteById(5L);
    }

    @Test
    void deleteShouldRejectCurrentAccount() {
        when(userMapper.selectById(1001L)).thenReturn(existingUser(1001L, 1, 1));

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.delete(1001L));

        assertEquals(ResultCode.FORBIDDEN, exception.getCode());
        verify(userMapper, never()).deleteById(1001L);
    }

    @Test
    void deleteShouldRejectLastActiveAdmin() {
        when(userMapper.selectById(5L)).thenReturn(existingUser(5L, 1, 1));
        when(userMapper.selectCount(any())).thenReturn(0L);

        BusinessException exception = assertThrows(BusinessException.class, () -> userService.delete(5L));

        assertEquals(ResultCode.FORBIDDEN, exception.getCode());
        verify(userMapper, never()).deleteById(5L);
    }

    @Test
    void getByUserNameShouldExposeStatusAndDeletedFlagForLoginCheck() {
        AuUser user = new AuUser();
        user.setId(5L);
        user.setUserName("testuser");
        user.setPassword("encoded-password");
        user.setIsAdmin(1);
        user.setStatus(0);
        user.setIsDeleted(1);
        when(userMapper.selectOne(any())).thenReturn(user);

        UserAuthDTO dto = userService.getByUserName("testuser");

        assertEquals(5L, dto.getId());
        assertEquals(0, dto.getStatus());
        assertEquals(1, dto.getIsDeleted());
    }

    private UserSaveDTO validDto() {
        UserSaveDTO dto = new UserSaveDTO();
        dto.setUserName("  testuser  ");
        dto.setPassword("Abc@123");
        dto.setConfirmPassword("Abc@123");
        dto.setNickName("测试用户");
        dto.setPhone("13800138000");
        dto.setIsAdmin(1);
        dto.setStatus(1);
        return dto;
    }

    private AuUser existingUser(Long id, int isAdmin, int status) {
        AuUser user = new AuUser();
        user.setId(id);
        user.setUserName("testuser");
        user.setIsAdmin(isAdmin);
        user.setStatus(status);
        return user;
    }
}
