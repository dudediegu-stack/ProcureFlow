package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.dto.CreatePurchaseRequestDTO;
import com.dudediegu.procureflow.service.RequestService;
import com.dudediegu.procureflow.vo.PurchaseRequestVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api/purchase-requests")
@RestController
public class RequestController {
    @Autowired
    private RequestService requestService;

    //1.创建申请草稿  DRAFT
    @PostMapping
    public Result<PurchaseRequestVO> purchaseRequests(@Valid @RequestBody CreatePurchaseRequestDTO createPurchaseRequestDTO,
                                                      Authentication authentication){
        Long currentUserId = (Long) authentication.getPrincipal();
        PurchaseRequestVO vo = requestService.purchaseRequests(createPurchaseRequestDTO,currentUserId);
        return Result.success(vo);

    }

    //2.草稿提交
    @PostMapping("/{requestId}/submit")
    public Result<PurchaseRequestVO> submitPurchaseRequest(@PathVariable Long requestId,
                                                           Authentication authentication){
        Long currentUserId = (Long) authentication.getPrincipal();
        PurchaseRequestVO vo = requestService.submitPurchaseRequest(requestId,currentUserId);
        return Result.success(vo);
    }

}
