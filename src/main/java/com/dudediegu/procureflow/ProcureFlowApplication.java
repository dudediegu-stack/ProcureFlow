package com.dudediegu.procureflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@EnableMethodSecurity
@SpringBootApplication
public class ProcureFlowApplication {


    //项目正式开始
    public static void main(String[] args) {
        SpringApplication.run(ProcureFlowApplication.class, args);
    }

}
