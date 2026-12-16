package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RejectRequestDTO {
    //拒绝的话必须填留言

    @NotBlank  @Size(max = 500)
    private String comment;
}
