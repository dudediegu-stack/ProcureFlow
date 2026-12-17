package com.dudediegu.procureflow.vo;

import com.dudediegu.procureflow.common.constant.PurchaseRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PurchaseRequestVO {
    private Long id;
    private String requestNo;
    private PurchaseRequestStatus status;

    //6.第六个接口新加我的明细
    private String userName;
    private String departmentName;


    private Long applicantId;
    private Long departmentId;
    private String reason;
    private LocalDate expectedDate;
    private LocalDateTime createdAt;
    
    // 嵌套明细列表
    private List<ItemVO> items;

    /**
     * 明细 VO（静态内部类）
     */
    @Data
    public static class ItemVO {
        private Long id;
        private Long productId;
        private String productName;
        private Integer quantity;
        private BigDecimal estimatedUnitPrice;
        private Integer orderedQuantity;
        private String remark;
    }
}