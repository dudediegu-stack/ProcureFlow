package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateUserDTO {

    //这个注解来自spring-boot-starter-validation 其中@Valid是开启这个注解的注解，开启开关

    @NotBlank //标注该传入的字符串不能为空
    private String username;
    @NotNull //标注输入的东西不能为空
    private String password;
    @NotBlank
    private String realName;
    @NotNull
    private Long departmentId;
}
