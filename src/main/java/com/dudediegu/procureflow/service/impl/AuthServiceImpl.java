package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dudediegu.procureflow.dto.LoginDTO;
import com.dudediegu.procureflow.entity.User;
import com.dudediegu.procureflow.mapper.UserMapper;
import com.dudediegu.procureflow.service.AuthService;
import com.dudediegu.procureflow.utils.JWTUtil;

import com.dudediegu.procureflow.vo.LoginVO;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.vo.UserInfoVO;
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





    /**
     * 登录：查用户 -> 验密码 -> 签发 token -> 组装响应。
     * 两条失败路径（用户不存在/密码错）共用同一异常与消息，见 GlobalExceptionHandler。
     */
    @Override
    public LoginVO login(LoginDTO loginDTO) {

        //1.根据用户名查询用户
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, loginDTO.getUsername());
        User user = userMapper.selectOne(queryWrapper);

        // 2. 用户不存在，统一抛出认证失败异常（不暴露“账号是否存在”）
        if (user == null) {
            throw new BadCredentialsException("用户名或密码错误");
        }

        // 3. BCrypt 校验：matches(明文, 库中哈希)。
        //    哈希自带随机盐，同一明文每次加密结果不同，永远不能 equals 比字符串
        if (!passwordEncoder.matches(loginDTO.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("用户名或密码错误");
        }

        //3.1如果用户名和密码都对了，核验该用户的状态对不对，停用状态接着抛401
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            // 注意：这里故意复用密码错误的文案，不要写"账号已停用"
            throw new BadCredentialsException("用户名或密码错误");
        }

        // 4. 组装用户上下文（和 /auth/me 共用同一个方法，一处定义两处出口）
        UserInfoVO userContext = buildUserContext(user);

        // 5. 签发 JWT：票里只装身份（userId/username），不装权限结论
        String token = jwtUtil.createToken(
                user.getId(),
                user.getUsername(),
                userContext.getRoles()
        );

        // 6. 登录响应 = token 信息 + 嵌套 user 对象（契约结构）
        LoginVO loginVO = new LoginVO();
        loginVO.setAccessToken(token);
        loginVO.setTokenType("Bearer");
        loginVO.setExpiresIn(jwtUtil.getExpirationMillis() / 1000);
        loginVO.setUser(userContext);
        return loginVO;
    }

    /**
     * GET /auth/me 的实现：userId 来自 Controller 从认证上下文取的当前登录人。
     *
     * <p>这里按 id 重查库而不是直接信 token 里的快照：
     * 票签发后用户可能离职、部门可能调整——身份看票，「现在的资料」看库。
     */
    @Override
    public UserInfoVO getMe(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            // 票是真的但人已不在库里（如被删号）：按未认证处理，
            // GlobalExceptionHandler 会转成 401
            throw new BadCredentialsException("登录状态已失效");
        }
        return buildUserContext(user);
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
