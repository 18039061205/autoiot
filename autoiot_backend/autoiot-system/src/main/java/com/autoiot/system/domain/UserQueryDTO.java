package com.autoiot.system.domain;

import lombok.Data;

@Data
public class UserQueryDTO {

    private String userName;
    private String nickName;
    private String phone;
    private Integer pageNum = 1;
    private Integer pageSize = 10;
}
