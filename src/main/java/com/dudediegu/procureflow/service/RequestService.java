package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.dto.*;
import com.dudediegu.procureflow.vo.ApprovalHistoryVO;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.PurchaseRequestItemVO;
import com.dudediegu.procureflow.vo.PurchaseRequestVO;

import java.time.LocalDate;
import java.util.List;

public interface RequestService {

    //用户草稿申请单 DRAFT
    PurchaseRequestVO purchaseRequests(CreatePurchaseRequestDTO createPurchaseRequestDTO, Long currentUserId);

    //提交草稿单
    PurchaseRequestVO submitPurchaseRequest(Long requestId, Long currentUserId);

    //同意草稿单
    PurchaseRequestVO approve(Long requestId,ApproveRequestDTO approveRequestDTO,Long currentUserId);

    //拒绝草稿单
    PurchaseRequestVO reject(Long requestId, RejectRequestDTO rejectRequestDTO, Long currentUserId);

    //修改草稿单
    PurchaseRequestVO updateRequest(Long requestId, UpdatePurchaseRequestDTO updatePurchaseRequestDTO, Long currentUserId);

    //查看我的明细
    PurchaseRequestVO viewItem(Long requestId, Long currentUserId);

    //分页查询
    PageVO<PurchaseRequestItemVO> list(String keyword, String status, Long departmentId, Long applicantId, LocalDate createdFrom, LocalDate createdTo, Integer page, Integer size, Long currentUserId);

    //撤销接口
    PurchaseRequestVO cancel(Long requestId, CancelRequestDTO cancelRequestDTO, Long currentUserId);

    //查看历史表里的数据
    List<ApprovalHistoryVO> viewHistory(Long requestId, Long currentUserId);
}
