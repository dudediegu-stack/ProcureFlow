package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    @Autowired
    private UserService userService;

    //根据用户id，返回其职位
    @GetMapping("/{userId}/roles")
    public Result<List<RoleVO>> roles(@PathVariable("userId") Long userId) {
        return Result.success(userService.roles(userId));
    }
}
