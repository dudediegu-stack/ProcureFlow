package com.dudediegu.procureflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.dudediegu.procureflow.common.constant.PurchaseRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("pf_purchase_request")
public class PurchaseRequest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String requestNo;
    private Long applicantId;
    //创建时申请人所在部门的快照
    private Long departmentId;
    private String reason;
    private LocalDate expectedDate;
    //MyBatis底层自动映射给status;
    private PurchaseRequestStatus status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
