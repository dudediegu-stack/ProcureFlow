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
    //注意 @Valid 必须紧贴 @RequestBody，校验的是这个 DTO；挂在基本类型上是空操作
    @PreAuthorize("hasRole('ADMIN')")//来自spring-boot-starter-security方法执行前
    //方法执行前从http请求中拿权限hasRole('ADMIN')自动为权限前加入"ROLE_"
    //如果不是Role_ADMIN，就抛出AccessDeniedException这个错误，让GlobalExceptionHandler来捕获返回403
    public Result<UserInfoVO> createUser(@Valid @RequestBody CreateUserDTO createUserDTO) {
        return Result.success(userService.createUser(createUserDTO));
    }

    //只有权限为admin的用户，才能增删用户的角色信息
    @PutMapping("/{userId}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    //校验开关必须放在 @RequestBody 前面才会触发 DTO 里的 @NotNull；
    //漏掉时 roleCodes=null 会一路流进 service 触发 NPE，异常无人认领被甩到 /error，
    //最后表现成一个没有任何响应体的 401（看起来像权限问题，其实是没人认领）
    public Result<UserInfoVO> assignRoles(@PathVariable("userId") Long userId,
                                         @Valid @RequestBody UpdateUserRolesDTO updateUserRolesDTO) {
        return Result.success(userService.assignRoles(userId, updateUserRolesDTO));
    }

    //部门的读与写已迁到 DepartmentController（/api/departments）：
    //部门是独立聚合根，挂在 /api/users 下会让后续路径变成 /api/users/departments/{id}
}
