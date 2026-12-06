package com.dudediegu.procureflow.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 一次性工具：生成 bcrypt 哈希，用于初始化演示账号。
 * 用法：右键 main → Run。生成后把结果写进 pf_user 并同步 data.sql。
 *
 * <p>注意：这不是测试。它不依赖 Spring 容器（encoder 是 new 出来的），
 * 之前标 @Test + @SpringBootTest 会让每次 mvn test 都白起一次容器空跑。
 * 所以这里去掉测试注解，保持为纯手动工具。
 */
public class PasswordGenerator {

    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        System.out.println("zhangsan: " + encoder.encode("zhangsanPassword"));
        System.out.println("lisi:     " + encoder.encode("lisiPassword"));
        System.out.println("wangwu:   " + encoder.encode("wangwuPassword"));
    }
}
