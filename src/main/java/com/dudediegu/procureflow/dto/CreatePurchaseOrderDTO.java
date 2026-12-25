package com.dudediegu.procureflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor

public class CreatePurchaseOrderDTO {

    @NotNull
    private Long supplierId;

    @NotNull
    private Long purchaseRequestId;

    private LocalDate expectedDate;
    @Size(max = 500)
    private String remark;

    @NotEmpty
    @Valid
    private List<OrderItemDTO> items;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class OrderItemDTO {
        //明细id是调用方唯一能决定的东西：买哪一条明细、买多少个。
        //单价与商品信息一律不许传——单价是服务器的决定（取自申请明细的预估价），
        //一旦允许前端传价，任何人都能把 12800 的商品下成 1 分钱，且日志里查不出问题。
        @NotNull
        private Long purchaseRequestItemId;

        @NotNull
        @Min(1)
        private Integer quantity;
    }
}
