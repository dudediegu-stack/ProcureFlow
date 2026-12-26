package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.dto.CreatePurchaseOrderDTO;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.PurchaseOrderVO;

import java.time.LocalDate;

public interface OrderService {

    //创建订单
    PurchaseOrderVO createOrder(CreatePurchaseOrderDTO purchaseOrderDTO,Long currentUserId);

    //分页查询看订单
    PageVO<PurchaseOrderVO> list(String keyword, Long supplierId, String status, Long purchaseRequestId, LocalDate createdFrom, LocalDate createdTo, Long creatorId, Integer page, Integer size);

    //展开展示详情
    PurchaseOrderVO detail(Long orderId,Long currentUserId);
}
