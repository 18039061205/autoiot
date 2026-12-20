package com.autoiot.project.entity;

import java.time.LocalDateTime;

import com.autoiot.common.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("au_project")
public class AuProject extends BaseEntity {

    private String projectName;
    private String projectDescription;
    private String projectAddr;
    private LocalDateTime projectStartTime;
    private Integer projectStatus;
    private Long projectUserId;
    private String projectUserName;
}
