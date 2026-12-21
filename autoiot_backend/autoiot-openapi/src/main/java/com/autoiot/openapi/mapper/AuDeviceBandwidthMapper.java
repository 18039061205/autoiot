package com.autoiot.openapi.mapper;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.autoiot.openapi.entity.AuDeviceBandwidth;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface AuDeviceBandwidthMapper extends BaseMapper<AuDeviceBandwidth> {

    @Select("""
            SELECT COUNT(*)
            FROM au_device_bandwidth
            WHERE device_id = #{deviceId}
              AND collect_time = #{collectTime}
            """)
    long countByDeviceAndCollectTime(
            @Param("deviceId") Long deviceId,
            @Param("collectTime") LocalDateTime collectTime
    );

    @Delete("""
            DELETE FROM au_device_bandwidth
            WHERE collect_time < #{cutoff}
            ORDER BY collect_time
            LIMIT #{batchSize}
            """)
    int deleteExpired(@Param("cutoff") LocalDateTime cutoff, @Param("batchSize") int batchSize);
}
