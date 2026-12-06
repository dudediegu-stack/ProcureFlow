package com.dudediegu.procureflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

//标注这是一个配置类
@Configuration
public class PasswordConfig {

    @Bean
    //密码加密器，旨在用户创建密码时，将其转化为一个不可逆的密文，传入数据库
    public PasswordEncoder passwordEncoder() {
        //passwordEncoder.encode("明文密码")
        //passwordEncoder.matches("明文密码", "数据库密文")
        return new BCryptPasswordEncoder();
    }
}
