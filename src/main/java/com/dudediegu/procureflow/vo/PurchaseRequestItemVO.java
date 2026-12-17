package com.dudediegu.procureflow.vo;

import com.dudediegu.procureflow.common.constant.PurchaseRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PurchaseRequestItemVO {

    //id, requestNo, status, applicantId, applicantName, departmentId, departmentName,
    //reason, expectedDate, createdAt, itemCount(商品行数), totalAmount(预估总额)
    private Long id;
    private String requestNo;
    private PurchaseRequestStatus status;
    private Long applicantId;
    private String applicantName;
    private Long departmentId;
    private String departmentName;
    private String reason;
    private LocalDate expectedDate;
    private LocalDateTime createdAt;
    private Integer itemCount;
    private BigDecimal totalAmount;
}
