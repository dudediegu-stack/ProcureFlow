package com.dudediegu.procureflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.dudediegu.procureflow.common.constant.PurchaseOrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("pf_purchase_order")
public class Order {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long purchaseRequestId;

    private Long supplierId;
    /** 状态：CREATED/PARTIALLY_SHIPPED/SHIPPED/PARTIALLY_RECEIVED/RECEIVED/CANCELLED */
    private PurchaseOrderStatus status;

    private LocalDate expectedDate;

    private BigDecimal totalAmount;

    private Long creatorId;

    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;


}
