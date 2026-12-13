package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.dto.CreateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserRolesDTO;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.service.UserService;
import com.dudediegu.procureflow.vo.UserInfoVO;
import com.dudediegu.procureflow.vo.UserListItemVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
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
    public Result<UserInfoVO> assignRoles(@PathVariable("userId") Long userId,
                                         @Valid @RequestBody UpdateUserRolesDTO updateUserRolesDTO) {
        return Result.success(userService.assignRoles(userId, updateUserRolesDTO));
    }

    //暂时设为权限为admin的用户才能查用户信息
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageVO<UserListItemVO>> pageUsers(
            //该注解默认为true，即必须填写
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String roleCode,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size
    ){
        PageVO<UserListItemVO> vo = userService.pageUsers(keyword,departmentId,roleCode,enabled,page,size);
        return Result.success(vo);
    }

    //查询用户信息，如果是自己的账号就可以查询，如果不是自己的就不能查，管理员权限可以查任何人
    @GetMapping("/{userId}")
    public Result<UserInfoVO> getUserDetail(@PathVariable("userId") Long userId, Authentication authentication) {
        //因为controller里做的是http协议，因此将其管理员权限在这里题取出来
        Long currentUserId = (Long) authentication.getPrincipal();
        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).anyMatch("ROLE_ADMIN"::equals);

        //具体判断再impl里实现
        UserInfoVO vo = userService.getUserDetail(userId,currentUserId,isAdmin);
        return Result.success(vo);
    }

    //管理员权限更改用户信息
    //只有管理员权限才能更改用户信息
    @PutMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<UserInfoVO> updateUser(@PathVariable("userId") Long userId, @Valid @RequestBody UpdateUserDTO updateUserDTO) {
        //更新完之后返回更新用户信息
        UserInfoVO vo = userService.updateUser(userId,updateUserDTO);
        return Result.success(vo);

    }



}
