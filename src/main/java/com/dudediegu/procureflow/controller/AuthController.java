package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.dto.LoginDTO;
import com.dudediegu.procureflow.service.AuthService;
import com.dudediegu.procureflow.vo.LoginVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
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
     * 登录。认证失败不再在这里 try/catch 吞成 200，
     * 由 GlobalExceptionHandler 统一按契约转成 401。
     */
    @PostMapping("/login")
    public ResponseEntity<Result<LoginVO>> login(@Valid @RequestBody LoginDTO loginDTO) {
        LoginVO loginVO = authService.login(loginDTO);
        return ResponseEntity.ok(Result.success(loginVO));
    }
}
