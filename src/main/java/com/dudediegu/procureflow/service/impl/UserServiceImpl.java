package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dudediegu.procureflow.dto.CreateUserDTO;
import com.dudediegu.procureflow.entity.User;
import com.dudediegu.procureflow.mapper.DepartmentMapper;
import com.dudediegu.procureflow.service.UserService;
import com.dudediegu.procureflow.vo.DepartmentVO;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.mapper.UserMapper;
import com.dudediegu.procureflow.vo.UserInfoVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private DepartmentMapper departmentMapper;

    //根据用户的id返回其对应的职位
    @Override
    public List<RoleVO> roles(Long userId) {
        List<RoleVO> roleList = userMapper.selectByUserId(userId);

        return roleList;

    }

    @Override
    //由管理员权限的账号来创建账号
    public UserInfoVO users(CreateUserDTO createUserDTO) {
        //业务层完成三件事
        //1.先查重确保用户表里没有相同的用户名
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, createUserDTO.getUsername());
        User queryUser = userMapper.selectOne(queryWrapper);
        if (queryUser != null) {
            //说明用户表里新建的和已有的重复了
            throw new DuplicateKeyException("用户名重复，请更换用户名");
        }


        //2.创建账号插入数据库的pf_user表 (记住，王数据库里插数据的时候，原密码要经过encode加密)
        User user = new User();

        user.setUsername(createUserDTO.getUsername());
        user.setPassword(passwordEncoder.encode(createUserDTO.getPassword()));
        user.setRealName(createUserDTO.getRealName());
        user.setDepartmentId(createUserDTO.getDepartmentId());
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        //状态默认创建时就是在职
        user.setStatus(1);
        userMapper.insert(user);//插入成功后MyBatis会自动生成id回填到user对象里
        Long id = user.getId();

        //2.将数据封装好返回UserInfoVO
        UserInfoVO userInfoVO = new UserInfoVO();
        //先根据部门id查询部门名称
        //封装好departmentVO在将其全部封装到userInfoVO里
        String departmentName = departmentMapper.selectNameById(createUserDTO.getDepartmentId());
        DepartmentVO departmentVO = new DepartmentVO();
        departmentVO.setId(createUserDTO.getDepartmentId());
        departmentVO.setName(departmentName);

        userInfoVO.setDepartment(departmentVO);
        userInfoVO.setUsername(createUserDTO.getUsername());
        userInfoVO.setDisplayName(createUserDTO.getRealName());
        userInfoVO.setId(id);
        userInfoVO.setRoles(Collections.emptyList());
        return userInfoVO;


    }
}
