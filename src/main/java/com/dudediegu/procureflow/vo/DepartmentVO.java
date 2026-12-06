package com.dudediegu.procureflow.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 部门简要信息，登录响应里的 user.department */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DepartmentVO {
    private Long id;
    private String name;
}
