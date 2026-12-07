package com.dudediegu.procureflow.filter;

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
            // token 无效/过期：不设置认证即可，后续 Security 会对受保护路径返回 401。
            // 这里吞掉异常没问题，但排查“带票仍 401”时要记得断点在这一层。
            SecurityContextHolder.clearContext();
            return;
        }

        filterChain.doFilter(request, response);
    }
}
