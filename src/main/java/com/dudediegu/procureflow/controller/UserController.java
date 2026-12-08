package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.dto.CreateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserRolesDTO;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.service.UserService;
import com.dudediegu.procureflow.vo.UserInfoVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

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

    //只有权限为Admin的才有权力创建账号，非权限Admin的抛出403
    @PostMapping
    //创建成功后返回用户信息
    //这里放Valid才能打开开关，使其输入不能为空
    @PreAuthorize("hasRole('ADMIN')")//来自spring-boot-starter-security方法执行前
    //方法执行前从http请求中拿权限hasRole('ADMIN')自动为权限前加入"ROLE_"
    //如果不是Role_ADMIN，就抛出AccessDeniedException这个错误，让GlobalExceptionHandler来捕获返回403
    public Result<UserInfoVO> users(@Valid @RequestBody CreateUserDTO createUserDTO) {
        return Result.success(userService.users(createUserDTO));
    }

    //只有权限为admin的用户，才能增删用户的角色信息
    @PutMapping("/{userId}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<UserInfoVO> roles(@Valid @PathVariable("userId") Long userId, @RequestBody UpdateUserRolesDTO updateUserRolesDTO) {
        UserInfoVO userInfoVO = userService.assignRoles(userId,updateUserRolesDTO);
        return Result.success(userInfoVO);

    }



}
