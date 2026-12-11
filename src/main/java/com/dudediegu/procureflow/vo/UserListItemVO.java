package com.dudediegu.procureflow.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserListItemVO {
    //用来展示每条记录的详细信息
    private Long id;
    private String username;
    private String displayName;
    private DepartmentVO department;
    private List<RoleVO> roles;
    private Boolean enabled;
}
