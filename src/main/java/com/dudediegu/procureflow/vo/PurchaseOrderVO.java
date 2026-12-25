package com.dudediegu.procureflow.vo;

import com.dudediegu.procureflow.common.constant.PurchaseOrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PurchaseOrderVO {

    private Long id;
    private String orderNo;
    private Long purchaseRequestId;
    private String requestNo;
    private Long supplierId;
    private String supplierName;
    private PurchaseOrderStatus status;
    private LocalDate expectedDate;
    private BigDecimal totalAmount;
    private Long creatorId;
    private String creatorName;
    private Integer itemCount;
    private List<PurchaseOrderItemVO> items;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
