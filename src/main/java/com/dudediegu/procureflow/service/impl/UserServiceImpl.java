package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dudediegu.procureflow.common.exception.BusinessNotFoundException;
import com.dudediegu.procureflow.dto.CreateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserRolesDTO;
import com.dudediegu.procureflow.entity.User;
import com.dudediegu.procureflow.mapper.DepartmentMapper;
import com.dudediegu.procureflow.mapper.RoleMapper;
import com.dudediegu.procureflow.mapper.UserRoleMapper;
import com.dudediegu.procureflow.service.UserService;
import com.dudediegu.procureflow.vo.DepartmentVO;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.mapper.UserMapper;
import com.dudediegu.procureflow.vo.UserInfoVO;
import org.springframework.beans.MethodInvocationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private DepartmentMapper departmentMapper;
    @Autowired
    private UserRoleMapper userRoleMapper;
    @Autowired
    private RoleMapper roleMapper;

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

    //由管理员来修改其身份信息
    @Override
    //修改的本质是先将你数据库里的信息清空，再去新增
    //由于涉及到删和增，对一个表多次操作，因此需要事务来保证一致性
    @Transactional
    public UserInfoVO assignRoles(Long userId, UpdateUserRolesDTO roles) {
        //1.目标用户必须存在，否则 404
        //1.1直接用Mybatis的根据用户id查询用户信息
        User user = userMapper.selectById(userId);
        if(user == null) {
            //直接返回404好吧
            throw new BusinessNotFoundException("该用户信息不存在" );
        }
        //2.先将该用户关联的pf_user_role所有数据全部删掉
        userRoleMapper.deleteByUserId(userId);

        //3.再插入新的code数据
        List<String> roleCodes = roles.getRoleCodes();
        //3.1这里要执行去重操作，防止前端传入两个一模一样的roleCode
        List<String> distinctRoleCodes = roleCodes.stream().distinct().collect(Collectors.toList());
        //3.2如果此时传入的是空值，因为前面做了审查这里不可能为null,只能是空集合,由于第二部已经把其相关信息删除了，所以这里直接返回就好
        if(!distinctRoleCodes.isEmpty()) {
            List<Long> roleIds = new ArrayList<>();
            for (String roleCode : distinctRoleCodes) {
                //获取每一个roleCode的id
                Long roleId = roleMapper.selectIdByCode(roleCode);
                //如果传入的roleCode不是数据库里的，那么此时roleId查出来的就是空的，这是不允许存在的，抛400；
                if(roleId == null) {
                    throw new IllegalArgumentException("传入的部门id不存在：" + roleCode);
                }
                roleIds.add(roleId);
            }
            userRoleMapper.insertBatch(userId, roleIds);

        } //不是空的进行业务逻辑，是空的话直接封装VO数据
        //4.最后封装为userInfoVO返回给前端
        UserInfoVO userInfoVO = new UserInfoVO();
        userInfoVO.setUsername(user.getUsername());
        userInfoVO.setDisplayName(user.getRealName());
        userInfoVO.setId(user.getId());
        userInfoVO.setRoles(roleCodes);

        String departmentName = departmentMapper.selectNameById(user.getDepartmentId());
        DepartmentVO departmentVO = new DepartmentVO();
        departmentVO.setId(user.getDepartmentId());
        departmentVO.setName(departmentName);

        userInfoVO.setDepartment(departmentVO);

        return userInfoVO;
    }
}
