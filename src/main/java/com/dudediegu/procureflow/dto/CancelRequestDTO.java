package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class CancelRequestDTO {

    //撤销必须给原因
    @NotBlank @Size(max = 500)
    private String reason;
}
