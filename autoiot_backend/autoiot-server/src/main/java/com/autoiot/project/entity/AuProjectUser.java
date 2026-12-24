package com.autoiot.project.entity;

import com.autoiot.common.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("au_project_user")
public class AuProjectUser extends BaseEntity {

    private Long projectId;
    private Long userId;
    private Integer projectRole;
}
