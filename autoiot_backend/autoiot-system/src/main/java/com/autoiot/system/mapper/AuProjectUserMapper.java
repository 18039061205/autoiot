package com.autoiot.system.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

import com.autoiot.system.entity.AuProjectUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface AuProjectUserMapper extends BaseMapper<AuProjectUser> {

    @Delete("DELETE FROM au_project_user WHERE user_id = #{userId}")
    int deleteByUserIdPhysically(@Param("userId") Long userId);

    @Delete("DELETE FROM au_project_user WHERE user_id = #{userId} AND (project_role IS NULL OR project_role <> #{role})")
    int deleteByUserIdAndRoleNotPhysically(@Param("userId") Long userId, @Param("role") Integer role);
}
