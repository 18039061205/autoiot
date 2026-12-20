package com.autoiot.system.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface AuProjectLeaderMapper {

    @Update("""
            UPDATE au_project
            SET project_user_name = #{nickName},
                updated_time = NOW(3),
                updated_by = #{operatorId}
            WHERE project_user_id = #{userId}
              AND is_deleted = 0
            """)
    int updateLeaderName(
            @Param("userId") Long userId,
            @Param("nickName") String nickName,
            @Param("operatorId") Long operatorId
    );
}
