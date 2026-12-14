package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dudediegu.procureflow.common.exception.BusinessBadRequestException;
import com.dudediegu.procureflow.common.exception.BusinessConflictException;
import com.dudediegu.procureflow.common.exception.BusinessNotFoundException;
import com.dudediegu.procureflow.dto.CreateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserDTO;
import com.dudediegu.procureflow.dto.UpdateUserRolesDTO;
import com.dudediegu.procureflow.entity.Department;
import com.dudediegu.procureflow.entity.User;
import com.dudediegu.procureflow.mapper.DepartmentMapper;
import com.dudediegu.procureflow.mapper.RoleMapper;
import com.dudediegu.procureflow.mapper.UserRoleMapper;
import com.dudediegu.procureflow.service.UserService;
import com.dudediegu.procureflow.vo.*;
import com.dudediegu.procureflow.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;


import java.util.*;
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
    private static final int MAX_PAGE_SIZE = 100;

    //根据用户的id返回其对应的职位
    @Override
    public List<RoleVO> roles(Long userId) {
        return userMapper.selectByUserId(userId);
    }

    @Override
    //由管理员权限的账号来创建账号
    public UserInfoVO createUser(CreateUserDTO createUserDTO) {
        //1.用户名查重：撞了是「业务冲突」409，不是「密码错误」401
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, createUserDTO.getUsername());
        if (userMapper.selectOne(queryWrapper) != null) {
            throw new BusinessConflictException("用户名已存在：" + createUserDTO.getUsername());
        }

        //2.所属部门必须是真实存在的部门。
        //  @NotNull 只挡「没传」，挡不住「传了个 999」。
        //  曾经这里是 selectNameById 查不到就 name=null、主键照填、插入照做，
        //  于是库里能出现「所属部门不存在」的用户（外键当初选择不加，只能服务端拦）。
        Department department = departmentMapper.selectById(createUserDTO.getDepartmentId());
        if (department == null) {
            throw new BusinessNotFoundException("所属部门不存在：" + createUserDTO.getDepartmentId());
        }

        //3.入库。密码必须 encode 后再落库，明文绝不入库
        User user = new User();
        user.setUsername(createUserDTO.getUsername());
        user.setPassword(passwordEncoder.encode(createUserDTO.getPassword()));
        user.setRealName(createUserDTO.getRealName());
        user.setDepartmentId(createUserDTO.getDepartmentId());
        user.setStatus(1);//新建即在职
        //createdAt/updatedAt 不在这里手写：实体交给数据库 DEFAULT CURRENT_TIMESTAMP 维护
        userMapper.insert(user);//插入成功后自增主键回填到 user 对象

        //4.出口。新建瞬间此人确实零角色，如实返回空数组（字段不缺失，只是为空）
        DepartmentVO departmentVO = new DepartmentVO();
        departmentVO.setId(department.getId());
        departmentVO.setName(department.getName());

        UserInfoVO userInfoVO = new UserInfoVO();
        userInfoVO.setId(user.getId());
        userInfoVO.setUsername(user.getUsername());
        userInfoVO.setDisplayName(user.getRealName());
        userInfoVO.setDepartment(departmentVO);
        userInfoVO.setRoles(Collections.emptyList());
        return userInfoVO;
    }

    //由管理员来修改其身份信息
    @Override
    //修改的本质是先清空该用户原有角色，再插入新角色集合
    //同一个聚合内「先删后插」必须原子：删完插失败会让人当场失权，因此整个方法进事务
    @Transactional
    public UserInfoVO assignRoles(Long userId, UpdateUserRolesDTO roles) {
        //1.目标用户必须存在，否则 404
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessNotFoundException("该用户信息不存在");
        }

        //2.先清空该用户在 pf_user_role 里的全部关联
        userRoleMapper.deleteByUserId(userId);

        //3.再插入新的角色集合
        List<String> roleCodes = roles.getRoleCodes();
        //去重：前端传两个一样的 code 等价于传一个，否则批量插入会自己撞 uk_user_role
        List<String> distinctRoleCodes = roleCodes.stream().distinct().collect(Collectors.toList());
        //空集合 = 清空全部角色，上一步的删除已经达成目的，不必插入。
        //（null 走不到这里：Controller 的 @Valid + DTO 的 @NotNull 已挡成 400）
        if (!distinctRoleCodes.isEmpty()) {
            List<Long> roleIds = new ArrayList<>();
            for (String roleCode : distinctRoleCodes) {
                Long roleId = roleMapper.selectIdByCode(roleCode);
                //字典里查不到的 code 必须挡在门口：
                //脏 code 写进关系表 = 鉴权时查不到 = 用户悄悄失权，且没人报错
                if (roleId == null) {
                    throw new BusinessBadRequestException("角色不存在：" + roleCode);
                }
                roleIds.add(roleId);
            }
            userRoleMapper.insertBatch(userId, roleIds);
        }

        //4.回最新状态
        DepartmentVO departmentVO = userMapper.selectDepartmentByUserId(user.getId());

        UserInfoVO userInfoVO = new UserInfoVO();
        userInfoVO.setId(user.getId());
        userInfoVO.setUsername(user.getUsername());
        userInfoVO.setDisplayName(user.getRealName());
        userInfoVO.setDepartment(departmentVO);
        userInfoVO.setRoles(distinctRoleCodes);
        return userInfoVO;
    }

    @Override
    //由管理员来查询用户列表
    public PageVO<UserListItemVO> pageUsers(String keyword, Long departmentId, String roleCode, Boolean enabled, Integer page, Integer size) {
        //1.参数兜底
        int pageNum = (page < 1 || page == null) ? 1 : page;
        int pageSize = (size < 1 || size == null) ? 10 : Math.min(size, MAX_PAGE_SIZE);

        //2.条件转换
        Integer status = null;
        if(enabled != null) {
            status = enabled ? 1 : 0;
        }

        //3.创建查询这一页
        IPage<UserListItemVO> pageParam = new Page<>(pageNum, pageSize);
        IPage<UserListItemVO> result = userMapper.selectUserPage(pageParam,keyword,departmentId,status,roleCode);

        //4.看一下当前这业有没有数据
        List<UserListItemVO> records = result.getRecords();
        if(records != null) {
            //5.把记录里面的所有用户id抽出来
            List<Long> userIds = records.stream().map(UserListItemVO::getId).collect(Collectors.toList());

            //6.再将其转换为UserRoleRow（加空集合判断，避免 in () 语法错误）
            List<UserRoleRow> userRoleRows = Collections.emptyList();
            if (!userIds.isEmpty()) {
                userRoleRows = userMapper.selectRolesByUserIds(userIds);
            }

            //7.根据用户id分组
            Map<Long, List<RoleVO>> roleMap = userRoleRows.stream()
                    .collect(Collectors.groupingBy(UserRoleRow::getUserId,
                            Collectors.mapping(row -> {
                                RoleVO roleVO = new RoleVO();
                                roleVO.setCode(row.getCode());
                                roleVO.setName(row.getName());
                                return roleVO;
                            }, Collectors.toList())));
            //8.给每条记录上的roles赋值
            records.forEach(vo -> vo.setRoles(roleMap.getOrDefault(vo.getId(), Collections.emptyList())));
        }

        return PageVO.of(result);
    }

    @Override
    //查询用户信息接口
    public  UserInfoVO getUserDetail(Long userId, Long currentUserId, boolean isAdmin) {
        //先判断权限问题，如果查的不是自己账号，又不是管理员权限就抛403
        if(!isAdmin && !userId.equals(currentUserId) ){
            //抛权限问题
            throw new AccessDeniedException("权限不足，无法查看该用户的详细信息");
        }

        //剩下的要么查自己的，要么是管理员来查信息
        User user = userMapper.selectById(userId);
        //判断用户是否为空，如果是空的话抛404；
        if(user == null) {
            throw new BusinessNotFoundException("查询该用户信息不存在");
        }

        UserInfoVO userInfoVO = buildUserContext(user);

        return userInfoVO;
    }

    @Override
    public UserInfoVO updateUser(Long userId, UpdateUserDTO updateUserDTO) {
        //1.先查询用户信息有没有，没有返回404
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessNotFoundException("该用户信息不存在，不能操作");
        }

        //2.查询此次有无有效更新，无有效更新返回400
        boolean hasName = StringUtils.hasText(updateUserDTO.getRealName());
        boolean hasDeptId = updateUserDTO.getDepartmentId() != null;
        boolean hasStatus = updateUserDTO.getEnabled() != null;
        if(!hasName && !hasDeptId && !hasStatus){
            //啥都没传的话返回400
            throw new BusinessBadRequestException("当前没传任何参数，请重新操做");
        }
        // 3. 部门存在性校验 → 400（只在本次要改部门时才查库）
        if (hasDeptId && !updateUserDTO.getDepartmentId().equals(user.getDepartmentId())) {
            Department dept = departmentMapper.selectById(updateUserDTO.getDepartmentId());
            if (dept == null) {
                throw new BusinessNotFoundException("该部门不存在");
            }
        }

        //4.管理员保护性校验，管理员不得轻易改变自己账号的停用状态
        Long currentUserId = (Long) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();

        if (hasStatus && Boolean.FALSE.equals(updateUserDTO.getEnabled())
                && Objects.equals(userId,currentUserId )) {
            throw new BusinessBadRequestException("不能停用当前帐号");
        }

        //5.更新账号
        User updateUser = new User();
        updateUser.setId(userId);
        if (hasName) {
            updateUser.setRealName(updateUserDTO.getRealName());
        }
        if (hasDeptId) {
            updateUser.setDepartmentId(updateUserDTO.getDepartmentId());
        }
        if (hasStatus) {
            // enabled(Boolean) -> status(Integer)：true=1 启用，false=0 停用
            updateUser.setStatus(Boolean.TRUE.equals(updateUserDTO.getEnabled()) ? 1 : 0);
        }
        userMapper.updateById(updateUser);

        //6.将更新的信息返回成vo,为保证返回的信息时最新的信息，再做一次查表操作
        User user1 = userMapper.selectById(userId);
        return buildUserContext(user1);
    }



    //给用户信息封装为UserInfo
    private UserInfoVO buildUserContext(User user) {
        List<String> roleCodes = userMapper.selectByUserId(user.getId()).stream()
                .map(RoleVO::getCode).collect(Collectors.toList());

        UserInfoVO userInfoVO = new UserInfoVO();
        userInfoVO.setId(user.getId());
        userInfoVO.setUsername(user.getUsername());
        userInfoVO.setRoles(roleCodes);
        userInfoVO.setDisplayName(user.getRealName());
        userInfoVO.setDepartment(userMapper.selectDepartmentByUserId(user.getId()));
        return userInfoVO;
    }
}
