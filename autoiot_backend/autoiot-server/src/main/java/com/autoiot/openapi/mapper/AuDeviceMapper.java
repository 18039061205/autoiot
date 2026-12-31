package com.autoiot.openapi.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import com.autoiot.openapi.entity.AuDevice;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface AuDeviceMapper extends BaseMapper<AuDevice> {
    @Update("UPDATE au_device SET agent_version = #{version} WHERE id = #{id} AND is_deleted = 0")
    int updateAgentVersion(@Param("id") Long id, @Param("version") String version);


    @Update("""
            UPDATE au_device
            SET online_status = 1,
                private_ip = #{privateIp},
                last_online_time = #{onlineTime},
                updated_time = #{onlineTime}
            WHERE id = #{deviceId}
              AND is_deleted = 0
            """)
    int markOnline(
            @Param("deviceId") Long deviceId,
            @Param("privateIp") String privateIp,
            @Param("onlineTime") java.time.LocalDateTime onlineTime
    );

    @Update("""
            UPDATE au_device
            SET online_status = 1,
                last_online_time = #{onlineTime},
                updated_time = #{onlineTime}
            WHERE id = #{deviceId}
              AND is_deleted = 0
            """)
    int touchOnline(
            @Param("deviceId") Long deviceId,
            @Param("onlineTime") java.time.LocalDateTime onlineTime
    );

    @Update("""
            UPDATE au_device
            SET online_status = 0,
                updated_time = #{currentTime}
            WHERE id = #{deviceId}
              AND online_status = 1
              AND is_deleted = 0
              AND (last_online_time IS NULL OR last_online_time < #{cutoff})
            """)
    int markOfflineIfStale(
            @Param("deviceId") Long deviceId,
            @Param("cutoff") java.time.LocalDateTime cutoff,
            @Param("currentTime") java.time.LocalDateTime currentTime
    );

    @Update("""
            UPDATE au_device
            SET online_status = 0,
                updated_time = #{currentTime}
            WHERE id = #{deviceId}
              AND is_deleted = 0
            """)
    int markOffline(
            @Param("deviceId") Long deviceId,
            @Param("currentTime") java.time.LocalDateTime currentTime
    );
}
