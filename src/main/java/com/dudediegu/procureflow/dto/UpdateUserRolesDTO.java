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
    @NotNull(message = "roleCodes 不能为空，清空角色请传空数组 []")
    private List<String> roleCodes;
}
