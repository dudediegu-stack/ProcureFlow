package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.dto.CreatePurchaseOrderDTO;
import com.dudediegu.procureflow.service.OrderService;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.PurchaseOrderVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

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

    //2.分页查询采购订单
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PURCHASER')")
    //页面只展示订单，详情还是自己点击去
    public Result<PageVO<PurchaseOrderVO>> list(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Long supplierId,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(required = false) Long purchaseRequestId,
                                                @RequestParam(required = false) LocalDate createdFrom,
                                                @RequestParam(required = false) LocalDate createdTo,
                                                @RequestParam(required = false) Long creatorId,
                                                @RequestParam(defaultValue = "1")  Integer page,
                                                @RequestParam(defaultValue = "10") Integer size) {
        PageVO<PurchaseOrderVO> vo = orderService.list(keyword,supplierId,status,purchaseRequestId,
                createdFrom,createdTo,creatorId,page,size);
        return Result.success(vo);
    }

    //3.采购订单详情
    @GetMapping("/{orderId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PURCHASER')")
    public Result<PurchaseOrderVO> detail(@PathVariable Long orderId, Authentication authentication){
        Long currentUserId = (Long) authentication.getPrincipal();
        PurchaseOrderVO vo = orderService.detail(orderId,currentUserId);
        return Result.success(vo);
    }
}
