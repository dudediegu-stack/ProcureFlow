package com.dudediegu.procureflow.controller;


import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.service.RoleService;
import com.dudediegu.procureflow.vo.RoleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
public class RoleController {
    @Autowired
    private RoleService roleService;

    //由管理员权限，返回所有角色表信息
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<RoleVO>> roles(){
        List<RoleVO> roles = roleService.roles();
        return Result.success(roles);
    }
}
