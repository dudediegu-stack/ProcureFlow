package com.dudediegu.procureflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("pf_supplier")
public class Supplier {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String contactName;
    private String phone;
    private String address;
    private Boolean enabled;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    //自动赋值
    private LocalDateTime updatedAt;
}
