package com.autoiot.system.domain;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;

import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserSaveDTO {

    private Long id;
    @Size(max = 50, message = "登录名最多50个字符")
    private String userName;
    @Size(max = 72, message = "密码最多72个字符")
    private String password;
    private String confirmPassword;
    @Size(max = 50, message = "昵称最多50个字符")
    private String nickName;
    @Size(max = 20, message = "电话最多20个字符")
    private String phone;
    @JsonDeserialize(using = LocalDateDeserializer.class)
    @PastOrPresent(message = "生日不能晚于今天")
    private LocalDate birthday;
    private Integer isAdmin;
    private Integer status;
    @Size(max = 500, message = "分配项目数量过多")
    private List<Long> projectIds;
}
