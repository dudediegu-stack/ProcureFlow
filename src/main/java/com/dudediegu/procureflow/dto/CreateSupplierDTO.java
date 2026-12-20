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
public class CreateSupplierDTO {

    @NotBlank @Size(max = 32)
    private String code;

    @NotBlank @Size(max = 100)
    private String name;

    //联系人的信息这些都可为空，允许后期补上
    @Size(max = 50)
    private String contactName;

    @Size(max = 20)
    private String phone;

    @Size(max = 200)
    private String address;

    @NotNull
    private Boolean enabled;
}
