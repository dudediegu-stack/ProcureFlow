package com.dudediegu.procureflow.vo;

import com.dudediegu.procureflow.common.constant.PurchaseRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ApprovalHistoryVO {
    //id, action, fromStatus, toStatus, operatorId, operatorName, comment, createdAt

    //返回历史表
    private Long id;
    private Long requestId;
    private String action;
    private PurchaseRequestStatus fromStatus;
    private PurchaseRequestStatus toStatus;
    private Long operatorId;
    private String comment;
    private LocalDateTime createdAt;

    private String operatorName;
}
