package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateUserRolesDTO {
    //给某人分配角色，本质先将其原有的角色删除完，再新增角色列表
    @NotNull //不允许为空，我传入一个空的集合表示我要删除你这个用户的所有角色列表
             //但如果传入 null 属于前端没传参数，必须报错
    private List<String> roleCodes;
}
