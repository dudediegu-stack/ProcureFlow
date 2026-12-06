package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dudediegu.procureflow.dto.LoginDTO;
import com.dudediegu.procureflow.entity.User;
import com.dudediegu.procureflow.mapper.UserMapper;
import com.dudediegu.procureflow.service.AuthService;
import com.dudediegu.procureflow.utils.JWTUtil;
import com.dudediegu.procureflow.vo.LoginVO;
import com.dudediegu.procureflow.vo.RoleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuthServiceImpl implements AuthService {
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JWTUtil jwtUtil;



    @Override
    //登录返回token
    public LoginVO login(LoginDTO loginDTO) {
        //根据用户名查询用户
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, loginDTO.getUsername());
        User user = userMapper.selectOne(queryWrapper);

        // 2. 用户不存在，统一抛出认证失败异常
        if (user == null) {
            throw new BadCredentialsException("用户名或密码错误");
        }

        // 3. 使用 BCrypt 校验密码
        if (!passwordEncoder.matches(
                loginDTO.getPassword(),
                user.getPassword())) {

            throw new BadCredentialsException("用户名或密码错误");
        }

        // 4. 查询当前用户角色
        List<RoleVO> roleList =
                userMapper.selectByUserId(user.getId());

        List<String> roleCodes = roleList.stream()
                .map(RoleVO::getCode)
                .collect(Collectors.toList());

        // 5. 签发 JWT
        String token = jwtUtil.createToken(
                user.getId(),
                user.getUsername(),
                roleCodes
        );

        // 6. 组装登录响应
        LoginVO loginVO = new LoginVO();

        loginVO.setAccessToken(token);
        loginVO.setTokenType("Bearer");
        loginVO.setExpiresIn(jwtUtil.getExpirationMillis() / 1000);
        loginVO.setUserId(user.getId());
        loginVO.setUsername(user.getUsername());
        loginVO.setDisplayName(user.getRealName());
        loginVO.setDepartment(userMapper.selectDepartmentByUserId(user.getId()));
        loginVO.setRoles(roleCodes);
        loginVO.setPermissions(Collections.emptyList());

        return loginVO;
    }
}
