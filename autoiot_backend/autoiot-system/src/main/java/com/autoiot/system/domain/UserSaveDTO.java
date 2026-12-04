package com.autoiot.system.domain;

import java.time.LocalDate;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;

import lombok.Data;

@Data
public class UserSaveDTO {

    private Long id;
    private String userName;
    private String password;
    private String nickName;
    private String phone;
    @JsonDeserialize(using = LocalDateDeserializer.class)
    private LocalDate birthday;
    private Integer isAdmin;
    private Integer status;
}
