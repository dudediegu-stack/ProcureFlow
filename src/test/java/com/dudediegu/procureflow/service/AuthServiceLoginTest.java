package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.dto.LoginDTO;
import com.dudediegu.procureflow.utils.JWTUtil;
import com.dudediegu.procureflow.vo.LoginVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 登录链路三连测：密码对 → 发 token；密码错 → 拒绝；用户不存在 → 拒绝。
 *
 * <p>拒绝路径断言的是 BadCredentialsException——「用户不存在」和「密码错误」
 * 必须走同一个异常、同一个对外响应，不给攻击者探测账号存在性的机会。
 */
@SpringBootTest
@ActiveProfiles("local")
class AuthServiceLoginTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private JWTUtil jwtUtil;

    /** 正确密码：签发三段式 token，且契约字段齐备（用户信息现嵌套在 user 里） */
    @Test
    void loginWithCorrectPasswordShouldIssueToken() {
        LoginVO vo = authService.login(new LoginDTO("wangwu", "wangwuPassword"));

        assertNotNull(vo.getAccessToken(), "应签发 token");
        // JWT 是 header.payload.signature 三段，点分
        assertEquals(3, vo.getAccessToken().split("\\.").length, "token 应为 JWT 三段结构");
        assertEquals("Bearer", vo.getTokenType());
        assertNotNull(vo.getExpiresIn());
        assertNotNull(vo.getUser(), "契约要求返回嵌套 user 对象");
        assertEquals("王五", vo.getUser().getDisplayName());
        assertNotNull(vo.getUser().getDepartment(), "契约要求 user.department");
        assertEquals(2, vo.getUser().getRoles().size(), "王五应带双角色");
    }

    /** 密码错误：无论错到哪一步，对外都是同一个 BadCredentialsException */
    @Test
    void loginWithWrongPasswordShouldReject() {
        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginDTO("wangwu", "wrong-password")));
    }

    /** 用户不存在：与密码错误同一个异常，不泄露“这个账号存在吗” */
    @Test
    void loginWithUnknownUserShouldRejectSameWay() {
        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginDTO("no-such-user", "whatever")));
    }

    /** 签出去的 token 必须能解析回原用户，签发/解析闭环成立 */
    @Test
    void issuedTokenShouldParseBackToSameUser() {
        LoginVO vo = authService.login(new LoginDTO("zhangsan", "zhangsanPassword"));

        Long userId = jwtUtil.getUserId(vo.getAccessToken());
        assertEquals(1L, userId, "token 应能解析回张三的 id=1");
        assertEquals("zhangsan", jwtUtil.getUserName(vo.getAccessToken()));
    }
}
