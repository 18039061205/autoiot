package com.autoiot.project.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface AuDeviceBandwidthMapper {

    @Select("SELECT collect_time, upload_speed FROM au_device_bandwidth "
            + "WHERE device_id = #{deviceId} AND collect_time >= #{start} AND collect_time < #{end} "
            + "ORDER BY collect_time, id")
    java.util.List<com.autoiot.project.domain.DeviceBandwidthVO> findDay(
            @Param("deviceId") Long deviceId,
            @Param("start") java.time.LocalDateTime start,
            @Param("end") java.time.LocalDateTime end);

    @Select("SELECT COUNT(*) FROM au_device_bandwidth WHERE device_id = #{deviceId}")
    long countByDeviceId(@Param("deviceId") Long deviceId);
}
