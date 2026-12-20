package com.autoiot.project.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

import com.autoiot.project.entity.AuProjectUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface AuProjectUserMapper extends BaseMapper<AuProjectUser> {

    @Delete("DELETE FROM au_project_user WHERE project_id = #{projectId}")
    int deleteByProjectIdPhysically(@Param("projectId") Long projectId);

    @Delete("DELETE FROM au_project_user WHERE user_id = #{userId}")
    int deleteByUserIdPhysically(@Param("userId") Long userId);
}
