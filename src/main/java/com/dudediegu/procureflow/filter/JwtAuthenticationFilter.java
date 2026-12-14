package com.dudediegu.procureflow.filter;

import com.dudediegu.procureflow.entity.User;
import com.dudediegu.procureflow.mapper.UserMapper;
import com.dudediegu.procureflow.utils.JWTUtil;
import com.dudediegu.procureflow.vo.RoleVO;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Component
@Slf4j
//继承基类，保证在一次http请求中，这个过滤器只被执行一次，防止重复执行
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JWTUtil jwtUtil;

    @Autowired
    private UserMapper userMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authorization =
                request.getHeader("Authorization");

        // 没有携带 Token，交给后续 Security 认证流程处理
        if (authorization == null ||
                !authorization.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorization.substring(7);

        try {

            // 签发时 subject 存的是用户名，userId 在 claim 里；
            Long userId = jwtUtil.getUserId(token);

            // 每次请求都按 id 重查用户：token 只证明"票是真的"，
            // 账号还在不在、有没有被停用，必须以库里当前状态为准。
            // 停用的账号不塞认证上下文，走下方与"伪造票"相同的出口：
            // 请求继续传给 Security，由 anyRequest().authenticated() 拒绝，
            // authenticationEntryPoint 统一回 401——停用即失效，旧票也不例外。
            User user = userMapper.selectById(userId);
            if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            // 每次请求都从数据库查询最新角色（票只装身份，不装权限结论）
            List<RoleVO> roleList =
                    userMapper.selectByUserId(userId);

            List<SimpleGrantedAuthority> authorities =
                    roleList.stream()
                            .map(role ->
                                    new SimpleGrantedAuthority(
                                            //权限前加Role_ 保证后续controller里的方法权限可以认证成功
                                            "ROLE_" + role.getCode()
                                    )
                            )
                            .collect(Collectors.toList());

            // 创建认证对象
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userId,
                            null,
                            authorities
                    );
            authentication.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

        } catch (Exception e) {
            log.error("JWT认证失败", e);
            SecurityContextHolder.clearContext();
            // 这里绝不能 return！
            // 一旦 return，请求链就在这里断掉：后面的 Spring Security 授权过滤器压根没机会运行，
            // 谁也没往 response 里写状态码，容器就按默认值回一个「HTTP 200 + 空响应体」。
            // 表现是「拿伪造票据打受保护接口，居然 200」——比 401 更危险，因为调用方会以为通过了。
            // 正确分工：过滤器只负责「能认出身份就塞上下文」，
            // 认不出就什么都不塞，把请求继续传下去，让 Security 的 anyRequest().authenticated()
            // 去拒绝，由 authenticationEntryPoint 统一回 401。
            // 对照上面「没有票」的分支——那里就是规规矩矩 doFilter 把请求交回去的。
        }

        filterChain.doFilter(request, response);
    }
}
