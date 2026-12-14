
package com.dudediegu.procureflow.service;
import com.dudediegu.procureflow.dto.CreateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserRolesDTO;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.vo.UserInfoVO;
import com.dudediegu.procureflow.vo.UserListItemVO;

import java.util.List;

public interface UserService {


    //根据用户id查询其对应的职位
    List<RoleVO> roles(Long userId);

    //由管理员权限的账号来创建账号
    //原名 users()：名词做动词，读 userService.users(dto) 看不出是「建号」还是「查列表」
    UserInfoVO createUser(CreateUserDTO createUserDTO);

    //由管理员来修改用户的身份
    UserInfoVO assignRoles(Long userId, UpdateUserRolesDTO roles);

    //由管理员来查询用户列表
    PageVO<UserListItemVO> pageUsers(String keyword, Long departmentId, String roleCode, Boolean enabled, Integer page, Integer size);

    //查询用户详细信息
    UserInfoVO getUserDetail(Long userId, Long currentUserId, boolean isAdmin);

    //更新用户信息
    UserInfoVO updateUser(Long userId, UpdateUserDTO updateUserDTO);


}
