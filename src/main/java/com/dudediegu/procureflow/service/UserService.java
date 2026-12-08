
package com.dudediegu.procureflow.service;
import com.dudediegu.procureflow.dto.CreateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserRolesDTO;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.vo.UserInfoVO;

import java.util.List;

public interface UserService {
    //根据用户id查询其对应的职位
    List<RoleVO> roles(Long userId);

    //由管理员权限的账号来创建账号
    UserInfoVO users(CreateUserDTO createUserDTO);

    //由管理员来修改用户的身份
    UserInfoVO assignRoles(Long userId, UpdateUserRolesDTO roles);
}
