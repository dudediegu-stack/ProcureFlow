package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.dto.CreatePurchaseRequestDTO;
import com.dudediegu.procureflow.vo.PurchaseRequestVO;

public interface RequestService {

    //用户草稿申请单 DRAFT
    PurchaseRequestVO purchaseRequests(CreatePurchaseRequestDTO createPurchaseRequestDTO, Long currentUserId);

    //提交草稿单
    PurchaseRequestVO submitPurchaseRequest(Long requestId, Long currentUserId);
}
