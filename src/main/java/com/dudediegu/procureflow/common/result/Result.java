package com.dudediegu.procureflow.common.result;

import lombok.Data;

import java.io.Serializable;

//自动生成有参无参构造器
@Data
//实现这个接口就是告诉JVM将该类的返回结果生成一个字节流
//作用： 1.如果需要将返回结果缓存到redis中时一般要实现该接口
//      2.便于存储数据库或文件里

public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 业务状态码 (成功为 "OK")
     */
    private String code;

    /**
     * 提示信息 (成功为 "success")
     */
    private String message;

    /**
     * 业务数据
     */
    private T data;

    /**
     * 时间戳
     */
    private String timestamp;

    private Result(String code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = String.valueOf(System.currentTimeMillis());
    }

    /**
     * 成功响应 (带数据)
     */
    public static <T> Result<T> success(T data) {
        return new Result<>("OK", "success", data);
    }

    /**
     * 成功响应 (无数据)
     */
    public static <T> Result<T> success() {
        return new Result<>("OK", "success", null);
    }

    /**
     * 失败响应
     */
    public static <T> Result<T> fail(String code, String message) {
        return new Result<>(code, message, null);
    }
}
