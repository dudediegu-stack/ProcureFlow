package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.dto.CreatePurchaseOrderDTO;
import com.dudediegu.procureflow.vo.PurchaseOrderVO;

public interface OrderService {

    //创建订单
    PurchaseOrderVO createOrder(CreatePurchaseOrderDTO purchaseOrderDTO,Long currentUserId);
}
