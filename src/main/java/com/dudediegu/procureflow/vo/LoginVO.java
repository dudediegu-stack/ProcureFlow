package com.dudediegu.procureflow.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 登录响应，字段命名对齐 docs/api/ProcureFlow-API.md 的 POST /auth/login 契约：
 * { "accessToken", "tokenType", "expiresIn", "user": { ... } }
 * 之前用 token/userName 自造命名，前端按契约对接时会拿到 null。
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

    private Long userId;
    private String username;
    private String displayName;
    private DepartmentVO department;
    private List<String> roles;

    /** 权限点第 4 周补，先返回空数组，已在契约文档标注 */
    private List<String> permissions;
}
