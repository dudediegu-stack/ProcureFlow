package com.dudediegu.procureflow.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@TableName("pf_user")
@Data
public class User {
    private Long id;
    private String username;
    private String password;
    private String realName;
    private Long departmentId;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
