package com.dudediegu.procureflow.common.exception;

/**
 * 业务冲突：请求本身没错，但和库里已有数据撞了（如部门名重复、用户名重复）→ 409。
 *
 * <p>为什么不直接 throw new DuplicateKeyException(...)：那个类是 Spring 对
 * JDBC 唯一索引冲突的翻译，语义是"数据库拒绝了这次写入"。拿它当业务校验结论，
 * 会让人误以为是数据库层报错。真正的并发冲突仍然会由 DuplicateKeyException
 * 兜底命中 GlobalExceptionHandler，两回事分开。
 */
public class BusinessConflictException extends RuntimeException {
    public BusinessConflictException(String message) {
        super(message);
    }
}
