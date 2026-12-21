package com.autoiot.project.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface AuDeviceBandwidthMapper {

    @Select("SELECT COUNT(*) FROM au_device_bandwidth WHERE device_id = #{deviceId}")
    long countByDeviceId(@Param("deviceId") Long deviceId);
}
