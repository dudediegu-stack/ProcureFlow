package com.dudediegu.procureflow.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * /auth/me 的 HTTP 全链路测试。
 *
 * <p>和之前 Service 层测试的本质区别：MockMvc 会走完整的 Web 过滤器链——
 * Spring Security 过滤器 -> JwtAuthenticationFilter -> DispatcherServlet -> Controller。
 * 也就是说票的「验签、解析 principal、塞上下文、@AuthenticationPrincipal 注入」
 * 这一段第一次被自动化覆盖（之前的 Service 测试是绕过这层的）。
 *
 * <p>token 从真实 POST /auth/login 响应里提取，不自己签——
 * 自己签会把「登录接口本身是否工作」排除在验证之外；真登录则连签发链一起守住。
 */
@SpringBootTest
@AutoConfigureMockMvc   // 提供 MockMvc：不发真实网络请求，但要过真实过滤器链
@ActiveProfiles("local")
class AuthMeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /** 登录并返回 accessToken，供受保护请求使用 */
    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        // 嵌套结构：data.user 之外，token 在 data.accessToken
        return root.path("data").path("accessToken").asText();
    }

    /** 主链路：真登录拿票 -> 带票打 /auth/me -> 返回王五的完整上下文 */
    @Test
    void loginThenMeShouldReturnCurrentUser() throws Exception {
        String token = loginAndGetToken("wangwu", "wangwuPassword");

        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                // 断言的是「票里的人」：userId=3 的票只能看到王五，
                // 哪怕打的是 /auth/me——它压根没有参数可篡改
                .andExpect(jsonPath("$.data.id").value(3))
                .andExpect(jsonPath("$.data.username").value("wangwu"))
                .andExpect(jsonPath("$.data.displayName").value("王五"))
                .andExpect(jsonPath("$.data.department.name").value("采购部"))
                .andExpect(jsonPath("$.data.roles.length()").value(2));
    }

    /** 不带票：应被 Security 拦在门外（401/403 均为拒绝，本配置下为 401） */
    @Test
    void meWithoutTokenShouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    /** 伪造的票：验签失败 -> 过滤器不塞上下文 -> 同样 401 */
    @Test
    void meWithGarbageTokenShouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer not.a.real.token"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * 冒烟：登录响应已按契约改为嵌套 user 结构。
     * 前端按 data.user.displayName 取值，这条测试就是防止结构回退成平铺。
     */
    @Test
    void loginResponseShouldUseNestedUserStructure() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"zhangsan\",\"password\":\"zhangsanPassword\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").isNumber())
                .andExpect(jsonPath("$.data.user.id").value(1))
                .andExpect(jsonPath("$.data.user.displayName").value("张三"))
                .andExpect(jsonPath("$.data.user.roles.length()").value(1));
    }
}
