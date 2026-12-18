package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.dto.*;
import com.dudediegu.procureflow.service.RequestService;
import com.dudediegu.procureflow.vo.ApprovalHistoryVO;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.PurchaseRequestItemVO;
import com.dudediegu.procureflow.vo.PurchaseRequestVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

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

    //3.同意申请
    @PostMapping("/{requestId}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public Result<PurchaseRequestVO> approve(@PathVariable Long requestId,
                                             @Valid @RequestBody(required = false) ApproveRequestDTO approveRequestDTO
    , Authentication authentication){
        Long currentUserId = (Long) authentication.getPrincipal();

        PurchaseRequestVO vo = requestService.approve(requestId,approveRequestDTO,currentUserId);
        return Result.success(vo);
    }

    //4.拒绝申请
    @PostMapping("/{requestId}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    public Result<PurchaseRequestVO> reject(@PathVariable Long requestId,
                                             @Valid @RequestBody RejectRequestDTO RejectRequestDTO
            , Authentication authentication){
        Long currentUserId = (Long) authentication.getPrincipal();

        PurchaseRequestVO vo = requestService.reject(requestId,RejectRequestDTO,currentUserId);
        return Result.success(vo);
    }

    //5.重新编辑，指还处在DRAFT状态的申请单可以拿回来修改。或者被经理拒绝的申请单也可以拿回来修改，修改完后状态变DRAFT可重新提交
    //这个业务不涉及历史表，点了提交后才进历史
    @PutMapping("/{requestId}")
    public Result<PurchaseRequestVO> updateRequest(@PathVariable Long requestId,
                                                   @Valid @RequestBody UpdatePurchaseRequestDTO updatePurchaseRequestDTO,
                                                   Authentication authentication){
        Long currentUserId = (Long) authentication.getPrincipal();
        PurchaseRequestVO vo = requestService.updateRequest(requestId,updatePurchaseRequestDTO,currentUserId);
        return Result.success(vo);
    }

    //6.查看我的明细,不同角色看到的东西不同
    //员工只能看草稿
    //主管不能看出自己以外的草稿，并且只能看本部门的
    //采购只能看已经同意过申请的
    @GetMapping("/{requestId}")
    public Result<PurchaseRequestVO> viewItem(@PathVariable Long requestId,Authentication authentication){
        Long currentUserId = (Long) authentication.getPrincipal();
        PurchaseRequestVO vo = requestService.viewItem(requestId,currentUserId);
        return Result.success(vo);
    }

    //7.分页查询
    //我的申请"页（员工）、"待我审批"页（经理）、"采购工作台"（采购）——三个页面调的是同一个接口，靠登录身份自动给出不同数据
    @GetMapping
    public Result<PageVO<PurchaseRequestItemVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long applicantId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate createdFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate createdTo,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
             Authentication authentication
    ){
        Long currentUserId = (Long) authentication.getPrincipal();
        PageVO<PurchaseRequestItemVO> vo = requestService.list(keyword,status,departmentId,applicantId,
                createdFrom,createdTo,page,size,currentUserId);

        return Result.success(vo);
    }

    //8.撤销接口
    @PostMapping("/{requestId}/cancel")
    public Result<PurchaseRequestVO> cancel(@PathVariable Long requestId,
                                            @RequestBody @Valid CancelRequestDTO cancelRequestDTO,
                                            Authentication authentication){
        Long currentUserId = (Long) authentication.getPrincipal();
        PurchaseRequestVO vo = requestService.cancel(requestId,cancelRequestDTO,currentUserId);
        return Result.success(vo);
    }

    //9.查历史表
    @GetMapping("/{requestId}/approval-history")
    public Result<List<ApprovalHistoryVO>> viewHistory(@PathVariable Long requestId,Authentication authentication){
        Long currentUserId = (Long) authentication.getPrincipal();
        List<ApprovalHistoryVO> listVO = requestService.viewHistory(requestId,currentUserId);
        return Result.success(listVO);
    }




}
