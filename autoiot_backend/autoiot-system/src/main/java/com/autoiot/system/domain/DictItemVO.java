package com.autoiot.system.domain;

import lombok.Data;

@Data
public class DictItemVO {

    private String dictType;
    private Integer dictCode;
    private String dictName;
    private Integer sort;
}
