package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.dto.LoginDTO;
import com.dudediegu.procureflow.service.AuthService;
import com.dudediegu.procureflow.vo.LoginVO;
import com.dudediegu.procureflow.vo.UserInfoVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * 登录。认证失败不在这里 try/catch 吞成 200，
     * 由 GlobalExceptionHandler 统一按契约转成 401。
     */
    @PostMapping("/login")
    public ResponseEntity<Result<LoginVO>> login(@Valid @RequestBody LoginDTO loginDTO) {
        LoginVO loginVO = authService.login(loginDTO);
        return ResponseEntity.ok(Result.success(loginVO));
    }

    /**
     * GET /auth/me —— 当前登录人的资料，全项目第一个「零入参」业务接口。
     *
     * <p>身份从哪来：JwtAuthenticationFilter 验票成功后，把认证对象放进了
     * SecurityContextHolder（底层是 ThreadLocal，每个请求一个线程，互不串号）。
     * Spring MVC 的 @AuthenticationPrincipal 就是从那个上下文里取 principal——
     * 我们过滤器里 principal 塞的是 Long userId，所以这里参数直接写 Long。
     *
     * <p>为什么没有任何参数：见 AuthService.getMe 注释——身份必须服务端判定。
     * 没带票 / 票无效的请求根本到不了这里（被 anyRequest().authenticated() 拦成 401）。
     */
    @GetMapping("/me")
    public ResponseEntity<Result<UserInfoVO>> me(
            @AuthenticationPrincipal Long currentUserId) {
        // 能走到这的行文说明票已通过过滤器验证；currentUserId 即票内 userId
        UserInfoVO me = authService.getMe(currentUserId);
        return ResponseEntity.ok(Result.success(me));
    }
}
