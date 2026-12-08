
package com.dudediegu.procureflow.service;
import com.dudediegu.procureflow.dto.CreateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserRolesDTO;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.vo.UserInfoVO;

import java.util.List;

public interface UserService {
    //根据用户id查询其对应的职位
    List<RoleVO> roles(Long userId);

    //由管理员权限的账号来创建账号
    //原名 users()：名词做动词，读 userService.users(dto) 看不出是「建号」还是「查列表」
    UserInfoVO createUser(CreateUserDTO createUserDTO);

    //由管理员来修改用户的身份
    UserInfoVO assignRoles(Long userId, UpdateUserRolesDTO roles);
}
