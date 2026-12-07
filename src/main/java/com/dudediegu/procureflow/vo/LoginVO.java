package com.dudediegu.procureflow.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应，严格对齐契约 POST /auth/login：
 * { "accessToken", "tokenType", "expiresIn", "user": { id, username, ... } }
 *
 * <p>变更说明：用户信息原先平铺在本类（userId/displayName/roles...），
 * 与契约的「嵌套 user 对象」不一致；现已改为嵌套 {@link UserInfoVO}，
 * 这份用户上下文同时被 GET /auth/me 复用——一个结构，两个出口。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginVO {

    /** 令牌（契约字段名 accessToken，不是 token） */
    private String accessToken;

    /** 令牌类型，固定 Bearer */
    private String tokenType = "Bearer";

    /** 有效期（秒） */
    private Long expiresIn;

    /** 登录用户上下文，与 /auth/me 返回的结构完全一致 */
    private UserInfoVO user;
}
