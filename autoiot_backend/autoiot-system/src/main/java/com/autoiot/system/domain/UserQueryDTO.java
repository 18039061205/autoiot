package com.autoiot.system.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserQueryDTO {

    @Size(max = 50, message = "登录名最多50个字符")
    private String userName;
    @Size(max = 50, message = "昵称最多50个字符")
    private String nickName;
    @Size(max = 20, message = "电话最多20个字符")
    private String phone;
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum = 1;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页最多100条")
    private Integer pageSize = 10;
}
