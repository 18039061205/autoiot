package com.autoiot.system.entity;

import java.time.LocalDate;

import com.autoiot.common.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("au_user")
public class AuUser extends BaseEntity {

    private String userName;
    private String password;
    private String nickName;
    private String phone;
    private LocalDate birthday;
    private Integer isAdmin;
    private Integer status;
}
