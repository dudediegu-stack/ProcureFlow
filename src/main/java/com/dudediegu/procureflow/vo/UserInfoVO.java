package com.dudediegu.procureflow.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 「当前用户是谁」的统一载体，同时服务两个出口：
 *   1. GET /auth/me 的响应体本体（契约字段：id/username/displayName/department/roles/permissions）
 *   2. POST /auth/login 响应里嵌套的 user 对象（契约里的 "user": { ... }）
 *
 * <p>为什么两个接口共享一个 VO：两处返回的就是同一份「用户上下文」，
 * 结构分叉早晚会对不齐；前端拉 /auth/me 和解析登录响应走同一套解析代码。
 *
 * <p>注意契约细节：这里字段名是 id（不是 userId），和登录响应外层曾用的
 * userId 平铺字段是两套结构——这次登录响应也改成嵌套 user 后，全项目只剩这一处定义。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserInfoVO {

    private Long id;
    private String username;
    private String displayName;
    private DepartmentVO department;

    /** 角色码列表，如 ["MANAGER","PURCHASER"] */
    private List<String> roles;

    /** 权限点第 4 周补，先返回空数组，已在契约文档标注 */
    private List<String> permissions;
}
