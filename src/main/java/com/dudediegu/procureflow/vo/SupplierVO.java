package com.dudediegu.procureflow.vo;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SupplierVO {

    private Long id;
    private String code;
    private String name;
    private String contactName;
    private String phone;
    private String address;
    private Boolean enabled;
    private LocalDateTime createdAt;

}
