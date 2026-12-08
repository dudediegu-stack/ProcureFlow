package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateDepartmentDTO {
    /**
     * 创建部门
     * name：必填
     * parentId：可选，不传表示创建根部门
     * managerUserId：可选，可后续再指定部门经理
     */
    @NotBlank //字符串不能为空
    private String name;

    private Long parentId;

    private Long managerUserId;
}
