package com.dudediegu.procureflow.common.exception;

/**
 * 业务参数不合法 → 400。
 *
 * <p>为什么不复用 IllegalArgumentException：Spring 框架内部（类型转换、反射调用等）
 * 也会抛它，一旦复用，框架自己的错误会被 GlobalExceptionHandler 伪装成
 * "业务参数错误"回给前端，排查时会被带偏方向。业务错误用业务异常说业务话。
 */
public class BusinessBadRequestException extends RuntimeException {
    public BusinessBadRequestException(String message) {
        super(message);
    }
}
