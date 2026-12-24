package com.autoiot.project.entity;

import com.autoiot.common.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("au_dict_item")
public class AuDictItem extends BaseEntity {

    private String dictType;
    private Integer dictCode;
    private String dictName;
    private Integer sort;
    private Integer status;
    private String remark;
}
