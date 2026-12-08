package com.dudediegu.procureflow.common.exception;

import com.dudediegu.procureflow.common.result.Result;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.servlet.NoHandlerFoundException;


/**
 * 全局异常处理：把异常统一翻译成契约约定的 HTTP 状态码 + Result 信封。
 * 之前 Controller 里 try/catch 把认证失败吞成 HTTP 200，违反契约（401）。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 认证失败：契约要求 401（用户不存在与密码错误同响应，不泄露账号是否存在） */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Result<Void>> handleBadCredentials(BadCredentialsException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Result.fail("AUTH_FAILED", "用户名或密码错误"));
    }

    /** 参数校验失败：契约要求 400 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .orElse("参数校验失败");
        return ResponseEntity.badRequest()
                .body(Result.fail("VALIDATION_ERROR", message));
    }

    /** 权限不足：契约要求 403 */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Result<Void>> handleAccessDenied(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Result.fail( "ACCESS_DENIED",  "权限不足，拒绝访问"));
    }

    //防止信息重复提交返回409
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Result<Void>> handleDuplicateKeyException(DuplicateKeyException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Result.fail("CONFLICT", "数据已存在，请勿重复提交"));
    }

    //用户必须存在，否则报404
    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<Result<Void>> handleNoHandlerFoundException(NoHandlerFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Result.fail("NOT_FOUND", "请求的资源不存在"));
    }

    /** 业务参数校验失败 */ //返回400
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Result<Void>> handleIllegalArgument(IllegalArgumentException e) {
        return ResponseEntity.badRequest()
                .body(Result.fail("VALIDATION_ERROR", e.getMessage()));
    }

    //信息不存在返回404
    @ExceptionHandler(BusinessNotFoundException.class)
    public ResponseEntity<Result<Void>> handleBusinessNotFound(BusinessNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Result.fail("NOT_FOUND", e.getMessage()));
    }

    /** 业务冲突（名称/用户名已存在）→ 409，消息是人话 */
    @ExceptionHandler(BusinessConflictException.class)
    public ResponseEntity<Result<Void>> handleBusinessConflict(BusinessConflictException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Result.fail("CONFLICT", e.getMessage()));
    }

    /** 业务参数不合法 → 400 */
    @ExceptionHandler(BusinessBadRequestException.class)
    public ResponseEntity<Result<Void>> handleBusinessBadRequest(BusinessBadRequestException e) {
        return ResponseEntity.badRequest()
                .body(Result.fail("VALIDATION_ERROR", e.getMessage()));
    }

}
