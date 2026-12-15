package com.dudediegu.procureflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreatePurchaseRequestDTO {

    @NotBlank  @Size(max=500)
    private String reason;

    @NotNull @Future //期望日期在本天之后
    private LocalDate expectedDate;

    @NotEmpty   @Valid //拦集合不能为null 和 空  嵌套类必须加@Valid注解，要不然不会钻进去检查每个元素是否为非空
    private List<PurchaseRequestItemDTO> items;

    @Data
    public static class PurchaseRequestItemDTO {
        @NotNull
        private Long productId;

        @NotNull @Min(1)
        private Integer quantity;

        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2)
        private BigDecimal estimatedUnitPrice;   // 钱用 BigDecimal，对应 DECIMAL

        @Size(max = 200)
        private String remark;
    }

}


