package com.autoiot.project.mapper;

import com.autoiot.project.entity.AuDeviceType;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface AuDeviceTypeMapper extends BaseMapper<AuDeviceType> {
    @org.apache.ibatis.annotations.Select("SELECT * FROM au_device_type WHERE is_deleted = 0 ORDER BY id FOR UPDATE")
    java.util.List<AuDeviceType> lockAll();
    @org.apache.ibatis.annotations.Select("SELECT * FROM au_device_type WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    AuDeviceType lockById(@org.apache.ibatis.annotations.Param("id") Long id);

}
