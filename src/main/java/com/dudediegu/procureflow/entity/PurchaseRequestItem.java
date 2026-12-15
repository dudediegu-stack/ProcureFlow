package com.dudediegu.procureflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("pf_purchase_request_item")
public class PurchaseRequestItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long requestId;
    private Long productId;
    private String productCode;
    private String productName;
    private Integer quantity;
    private BigDecimal estimatedUnitPrice;
    private Integer orderedQuantity;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
