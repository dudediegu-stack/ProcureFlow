package com.dudediegu.procureflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("pf_approval_history")
public class ApprovalHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long RequestId;
    private String action;
    private String fromStatus;
    private String toStatus;
    private Long operator;
    private String comment;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

}
