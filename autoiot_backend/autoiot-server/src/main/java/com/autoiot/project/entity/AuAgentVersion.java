package com.autoiot.project.entity;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
@Data
@TableName("agent_version")
public class AuAgentVersion {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String version;
    private String deviceType;
    private String url;
    private String remark;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdTime;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updatedTime;
    @TableField(fill = FieldFill.INSERT) private Long createdBy;
    @TableField(fill = FieldFill.INSERT_UPDATE) private Long updatedBy;
    @TableLogic @TableField(fill = FieldFill.INSERT) private Integer isDeleted;
    @Version private Integer lockVersion = 0;
}
