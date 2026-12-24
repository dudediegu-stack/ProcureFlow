package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateSupplierDTO {

    @Size(min = 1, max = 100)  //空串挡掉，放掉null
    @Pattern(regexp = ".*\\S.*", message = "供应商名称不能为空白")
    private String name;

    //contactName @Size(max = 50)、phone @Size(max = 20)、address @Size(max = 200)

    @Size(max = 50)
    private String contactName;

    @Size(max = 20)
    private String phone;

    @Size(max = 200)
    private String address;

    private Boolean enabled;

}
