package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.dto.CreatePurchaseOrderDTO;
import com.dudediegu.procureflow.service.OrderService;
import com.dudediegu.procureflow.vo.PurchaseOrderVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/purchase-orders")
public class OrderController {
    @Autowired
    private OrderService orderService;

    //1.创建订单
    //只能由采购员和管理员添加
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PURCHASER')")
    public Result<PurchaseOrderVO> createOrder(@RequestBody @Valid CreatePurchaseOrderDTO purchaseOrderDTO, Authentication authentication) {
        Long currentUserId = (Long) authentication.getPrincipal();
        PurchaseOrderVO vo = orderService.createOrder(purchaseOrderDTO,currentUserId);
        return Result.success(vo);
    }
}
