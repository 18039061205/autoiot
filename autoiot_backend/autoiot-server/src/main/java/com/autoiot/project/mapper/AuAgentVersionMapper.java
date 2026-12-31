package com.autoiot.project.mapper;
import java.util.List;
import org.apache.ibatis.annotations.Select;
import com.autoiot.project.entity.AuAgentVersion;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
public interface AuAgentVersionMapper extends BaseMapper<AuAgentVersion> {
    @Select("SELECT * FROM agent_version WHERE is_deleted = 0 ORDER BY id FOR UPDATE")
    List<AuAgentVersion> lockAll();
}
