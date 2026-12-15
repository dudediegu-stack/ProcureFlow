package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateProductDTO {

    @NotBlank
    @Size(max = 32 ,message = "编码不能超过32位")
    private String code;
    @NotBlank
    @Size(max = 100 ,message = "商品名称不能超过100位")
    private  String name;

    @Size(max = 50 ,message = "种类名称不能超过50位")
    private String category;

    @Size(max = 200, message = "规格描述不能超过两百个字符")
    private String spec;

    //新创建的默认为1
    private Integer enabled;
}
