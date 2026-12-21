package com.autoiot.openapi.mapper;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.autoiot.openapi.entity.AuDeviceWarning;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface AuDeviceWarningMapper extends BaseMapper<AuDeviceWarning> {

    @Select("""
            SELECT COUNT(*)
            FROM au_device_warning
            WHERE warning_type = #{warningType}
              AND sn = #{sn}
              AND warning_time > #{since}
            """)
    long countRecent(
            @Param("warningType") int warningType,
            @Param("sn") String sn,
            @Param("since") LocalDateTime since
    );
}
