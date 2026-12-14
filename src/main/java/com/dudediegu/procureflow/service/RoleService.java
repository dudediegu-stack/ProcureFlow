package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.vo.RoleVO;

import java.util.List;

public interface RoleService {

    //管理员权限可以返回所有角色信息
    List<RoleVO> roles();
}
