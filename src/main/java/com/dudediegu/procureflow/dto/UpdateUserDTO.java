package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateUserDTO {
    //更改用户数据
    //这个接口是管理员修改的，其不能直接修改密码吧

    //用户名创建后不可更改
    @Size(max = 50, message = "姓名长度不能超过50")
    private String realName;

    private Long departmentId;

    private Boolean enabled;

}
