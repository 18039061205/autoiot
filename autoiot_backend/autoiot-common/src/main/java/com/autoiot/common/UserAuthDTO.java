package com.autoiot.common;

import java.io.Serializable;

import lombok.Data;

@Data
public class UserAuthDTO implements Serializable {

    private Long id;
    private String userName;
    private String password;
    private Integer isAdmin;
    private Integer status;
    private Integer isDeleted;
}
