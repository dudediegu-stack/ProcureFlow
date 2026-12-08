package com.dudediegu.procureflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@TableName("pf_user")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class User {
    /**
     * 主键跟随数据库 AUTO_INCREMENT。
     * MyBatis-Plus 默认是雪花 ID（ASSIGN_ID），会绕过建表语句的自增，
     * 生成 2130280742816268290 这种 19 位数——超出 JS Number 的安全整数范围
     * （2^53 ≈ 9.0e15），前端拿到就是精度丢失的错值，再拿它回传必定 404。
     * 建表时定的就是 AUTO_INCREMENT，这里显式对齐，不靠默认值。
     */
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String realName;
    private Long departmentId;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
