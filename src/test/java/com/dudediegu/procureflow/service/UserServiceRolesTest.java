package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.service.UserService;
import com.dudediegu.procureflow.vo.RoleVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证「查某人全部角色」这条链路真的能从 MySQL 取回正确数据。
 *
 * <p>为什么直接注入 UserService 而不是调 HTTP：
 * Service 是业务规则的落点，把它和 Web 层解耦开，测的就是纯业务；
 * Web 层（401、JSON 序列化）交给后面的 MockMvc 或手工请求去验。
 */
@SpringBootTest          // 起完整 Spring 容器，Bean 之间真实注入，不用手写 new
@ActiveProfiles("local") // 测试也是独立运行环境，必须自己声明激活哪个 profile
class UserServiceRolesTest {

    /** 容器里真实的那个 Bean，由 Spring 注入，不是 new 出来的假对象。 */
    @Autowired
    private UserService userService;

    /**
     * 双角色场景：王五(user_id=3) 身兼主管与采购员。
     * 这条用例守的是「一人多角色」这条业务规则，也是整个 RBAC 建模的根基。
     */
    @Test
    void wangwuShouldHaveBothManagerAndPurchaserRoles() {
        Result<List<RoleVO>> result = userService.roles(3L);

        // 第一层：响应信封符合契约（对齐 docs/api/ProcureFlow-API.md 的统一响应）
        assertEquals("OK", result.getCode(), "成功时业务码应为 OK");

        // 第二层：数据条数。写死 2 而不是「至少 2」，多一条也算错
        List<RoleVO> roles = result.getData();
        assertEquals(2, roles.size(), "王五应恰好 2 个角色，多了说明出现重复授权");

        // 第三层：具体是哪两个。只查条数不看内容，等于没测
        List<String> codes = roles.stream().map(RoleVO::getCode).toList();
        assertTrue(codes.contains("MANAGER"), "王五应有 MANAGER，实际=" + codes);
        assertTrue(codes.contains("PURCHASER"), "王五应有 PURCHASER，实际=" + codes);
    }

    /**
     * 单角色场景：张三(user_id=1) 只有员工角色。
     * 和上一条互为对照——如果哪天 JOIN 写错成「返回所有角色」，
     * 双角色那条测不出来，这条会立刻抓到。
     */
    @Test
    void zhangsanShouldHaveOnlyEmployeeRole() {
        Result<List<RoleVO>> result = userService.roles(1L);

        List<RoleVO> roles = result.getData();
        assertEquals(1, roles.size(), "张三只该有 1 个角色");
        assertEquals("EMPLOYEE", roles.get(0).getCode(), "张三的角色应为 EMPLOYEE");
    }

    /**
     * 边界：不存在的人。不抛异常、返回空集合，而不是 null。
     * 前端拿到 null 会直接报错，拿到 [] 只是显示空列表。
     */
    @Test
    void unknownUserShouldReturnEmptyRoleList() {
        Result<List<RoleVO>> result = userService.roles(9999L);

        assertTrue(result.getData().isEmpty(), "不存在的人应返回空集合，而不是 null 或抛异常");
    }
}
