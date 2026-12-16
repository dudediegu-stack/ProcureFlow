package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ApproveRequestDTO {

    //同意的话可以不附加留言
    @Size(max = 500)
    private String comment;
}
