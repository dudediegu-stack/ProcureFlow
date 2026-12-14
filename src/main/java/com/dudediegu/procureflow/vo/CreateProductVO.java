package com.dudediegu.procureflow.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateProductVO {
    //把新建产品的属性全返回过去
    private Long id;

    private String code;

    private String name;

    private String category;

    private String spec;

    private Integer enabled;

    private LocalDateTime createdAt;
}
