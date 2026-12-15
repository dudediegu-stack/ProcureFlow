package com.dudediegu.procureflow.service.impl;

import com.dudediegu.procureflow.common.constant.ApprovalHistoryActionConstant;
import com.dudediegu.procureflow.common.exception.BusinessBadRequestException;
import com.dudediegu.procureflow.common.exception.BusinessConflictException;
import com.dudediegu.procureflow.common.exception.BusinessNotFoundException;
import com.dudediegu.procureflow.dto.CreatePurchaseRequestDTO;
import com.dudediegu.procureflow.entity.*;
import com.dudediegu.procureflow.mapper.*;
import com.dudediegu.procureflow.service.RequestService;
import com.dudediegu.procureflow.vo.PurchaseRequestVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.dudediegu.procureflow.common.constant.PurchaseRequestStatus.DRAFT;
import static com.dudediegu.procureflow.common.constant.PurchaseRequestStatus.PENDING_APPROVAL;

@Service
public class RequestServiceImpl implements RequestService {
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PurchaseRequestMapper purchaseRequestMapper;
    @Autowired
    private PurchaseRequestItemMapper purchaseRequestItemMapper;
    @Autowired
    private ApprovalHistoryMapper approvalHistoryMapper;

    //用户创建草稿单
    @Transactional
    @Override
    public PurchaseRequestVO purchaseRequests(CreatePurchaseRequestDTO createPurchaseRequestDTO, Long currentUserId) {
        //1. 明细去重校验：items 里 productId 重复 → 400（同一种商品写两行没有业务意义，
        List<CreatePurchaseRequestDTO.PurchaseRequestItemDTO> items = createPurchaseRequestDTO.getItems();
        List<Long> productIds = items.stream().map(CreatePurchaseRequestDTO.PurchaseRequestItemDTO::getProductId)
                .collect(Collectors.toList());

        if (productIds.size() != productIds.stream().distinct().count()) {
            throw new BusinessBadRequestException("商品重复，请重新上传");
        }

        //2. 商品校验：把 items 的 productId 收集起来一次查库（selectBatchIds，
        Map<Long, Product> productMap = verifyItem(productIds);

        //3. 查申请人当前部门（user 表），作为 department_id 快照
        User user = userMapper.selectById(currentUserId);
        Long departmentId = user.getDepartmentId();

        //4. 插主表：status=DRAFT，request_no 暂空
        PurchaseRequest purchaseRequest = new PurchaseRequest();
        purchaseRequest.setApplicantId(currentUserId);
        purchaseRequest.setDepartmentId(departmentId);
        purchaseRequest.setReason(createPurchaseRequestDTO.getReason());
        purchaseRequest.setExpectedDate(createPurchaseRequestDTO.getExpectedDate());
        purchaseRequest.setStatus(DRAFT);
        purchaseRequestMapper.insert(purchaseRequest);
        //5. 回填单号："PR" + String.format("%06d", id)，updateById

        Long id = purchaseRequest.getId();
        String requestNo = "PR" + String.format("%06d", id);
        purchaseRequest.setRequestNo(requestNo);

        // 只更新 request_no 这一个字段，别整行覆盖
        PurchaseRequest update = new PurchaseRequest();
        update.setId(id);
        update.setRequestNo(requestNo);
        purchaseRequestMapper.updateById(update);
        //6. 组装明细：从第2步查出的商品取 code/name 做快照，ordered_quantity=0，逐行插入
        List<PurchaseRequestItem> itemEntities = new ArrayList<>();
        for (CreatePurchaseRequestDTO.PurchaseRequestItemDTO dtoItem : items) {
            Product product = productMap.get(dtoItem.getProductId());

            PurchaseRequestItem item = new PurchaseRequestItem();
            item.setRequestId(id);
            item.setProductId(product.getId());
            item.setProductCode(product.getCode());
            item.setProductName(product.getName());
            item.setQuantity(dtoItem.getQuantity());
            item.setEstimatedUnitPrice(dtoItem.getEstimatedUnitPrice());
            item.setOrderedQuantity(0);
            item.setRemark(dtoItem.getRemark());

            purchaseRequestItemMapper.insert(item); // 插完 id 自动回填到 item
            itemEntities.add(item);
        }
        //7. 组装 VO 返回（主单+明细都带 id）
        PurchaseRequestVO vo = getPurchaseRequestVO(createPurchaseRequestDTO, currentUserId, purchaseRequest, requestNo, departmentId, itemEntities);
        return vo;
    }

    //返回vo
    private static PurchaseRequestVO getPurchaseRequestVO(CreatePurchaseRequestDTO createPurchaseRequestDTO, Long currentUserId, PurchaseRequest purchaseRequest, String requestNo, Long departmentId, List<PurchaseRequestItem> itemEntities) {
        PurchaseRequestVO vo = new PurchaseRequestVO();
        vo.setId(purchaseRequest.getId());
        vo.setRequestNo(requestNo);
        vo.setStatus(purchaseRequest.getStatus());   // 枚举转字符串，见下方提醒
        vo.setApplicantId(currentUserId);
        vo.setDepartmentId(departmentId);
        vo.setReason(createPurchaseRequestDTO.getReason());
        vo.setExpectedDate(createPurchaseRequestDTO.getExpectedDate());
        vo.setCreatedAt(purchaseRequest.getCreatedAt());

        List<PurchaseRequestVO.ItemVO> itemVOs = new ArrayList<>();
        for (PurchaseRequestItem item : itemEntities) {
            PurchaseRequestVO.ItemVO itemVO = new PurchaseRequestVO.ItemVO();
            itemVO.setId(item.getId());
            itemVO.setProductId(item.getProductId());
            itemVO.setProductName(item.getProductName());
            itemVO.setQuantity(item.getQuantity());
            itemVO.setEstimatedUnitPrice(item.getEstimatedUnitPrice());
            itemVO.setOrderedQuantity(item.getOrderedQuantity());
            itemVO.setRemark(item.getRemark());
            itemVOs.add(itemVO);
        }
        vo.setItems(itemVOs);
        return vo;
    }

    //审查明细单是否合法
    private Map<Long,Product> verifyItem(List<Long> productIds) {
        //- 不存在 → 404（或400，带上具体 productId，别只说"商品无效"）
        //2.1存在性校验
        List<Product> products = productMapper.selectBatchIds(productIds);
        Map<Long, Product> productMap = products.stream().collect(Collectors.toMap(Product::getId, p -> p));
        List<Long> misIds = productIds.stream().filter(id -> !productMap.containsKey(id)).collect(Collectors.toList());
        if(!misIds.isEmpty()) {
            //将其打印出俩
            throw new BusinessBadRequestException("该商品不存在" + misIds);
        }

        //- enabled=0 → 409 或 400：停用商品不可再申请（主数据逻辑删除的业务闭环！）
        //2.2商品状态处于停售
        List<Product> disEnabledProducts = products.stream().filter(product -> !Integer.valueOf(1).equals(product.getEnabled())).collect(Collectors.toList());
        //不管了直接抛停售的商品
        if (disEnabledProducts != null && !disEnabledProducts.isEmpty()) {
            List<String> disabledNames = disEnabledProducts.stream()
                    .map(Product::getName)
                    .collect(Collectors.toList());
            throw new BusinessBadRequestException("以下商品已停售，不可申请：" + disabledNames);
        }
        return productMap;
    }

    @Override
    //提交草稿表
    @Transactional(rollbackFor = Exception.class)
    public PurchaseRequestVO submitPurchaseRequest(Long requestId, Long currentUserId) {
        //1.先检查request存不存在，不存在抛404
        PurchaseRequest purchaseRequest = purchaseRequestMapper.selectById(requestId);
        if (purchaseRequest == null) {
            throw new BusinessNotFoundException("当前申请单不存在，请重新操作");
        }
        //2.检查申请人对不对，个人只能交个人的 抛403
        if(!currentUserId.equals(purchaseRequest.getApplicantId())) {
            throw new AccessDeniedException("申请人权限不对，请重新操作");
        }
        //3.检查草稿单的状态对不对，必须是DRAFT 抛409
        if(purchaseRequest.getStatus() != DRAFT) {
            throw new BusinessConflictException("当前申请单状态不合法，请重新操作");
        }

        //4.检查明细单合不合法，可以复用上面方法
        List<PurchaseRequestItem> purchaseRequestItems = purchaseRequestItemMapper.selectByRequestId(requestId);
        List<Long> productIds = purchaseRequestItems.stream().map(PurchaseRequestItem::getProductId).collect(Collectors.toList());
        if(productIds.isEmpty()) {
            throw new BusinessConflictException("状态异常请检查后重新提交");
        }
        verifyItem(productIds);

        //5.更新request表，将状态从DRAFT 到 PENDING_APPROVAL
        int i = purchaseRequestMapper.updateStatusIfMatch(requestId, DRAFT, PENDING_APPROVAL);
        if(i == 0){
            //说明此时已经不是DRAFT了，更新没成功
            throw new BusinessConflictException("订单状态异常请刷新重试！");
        }
        //6.插入历史表，其action为SUBMIT,涉及多表操作，要用事务
        ApprovalHistory approvalHistory = new ApprovalHistory();
        approvalHistory.setRequestId(requestId);
        approvalHistory.setAction(ApprovalHistoryActionConstant.APPROVAL_HISTORY_SUBMIT);
        approvalHistory.setFromStatus(DRAFT);
        approvalHistory.setToStatus(PENDING_APPROVAL);
        approvalHistory.setOperatorId(currentUserId);
        approvalHistoryMapper.insert(approvalHistory);

        //7.最后封装vo,这里也可以复用上面逻辑
        PurchaseRequestVO purchaseRequestVO = buildPurchaseRequestVO(purchaseRequest, purchaseRequestItems);
        return purchaseRequestVO;

    }
    private PurchaseRequestVO buildPurchaseRequestVO(PurchaseRequest purchaseRequest,
                                                     List<PurchaseRequestItem> items) {
        PurchaseRequestVO vo = new PurchaseRequestVO();
        vo.setId(purchaseRequest.getId());
        vo.setRequestNo(purchaseRequest.getRequestNo());
        // 枚举转字符串，如果实体里 status 已经是 String 就去掉 .name()
        vo.setStatus(PENDING_APPROVAL);
        vo.setApplicantId(purchaseRequest.getApplicantId());
        vo.setDepartmentId(purchaseRequest.getDepartmentId());
        vo.setReason(purchaseRequest.getReason());
        vo.setExpectedDate(purchaseRequest.getExpectedDate());
        vo.setCreatedAt(purchaseRequest.getCreatedAt());

        // 明细列表
        List<PurchaseRequestVO.ItemVO> itemVOList = new ArrayList<>();
        if (items != null && !items.isEmpty()) {
            itemVOList = items.stream().map(item -> {
                PurchaseRequestVO.ItemVO itemVO = new PurchaseRequestVO.ItemVO();
                itemVO.setId(item.getId());
                itemVO.setProductId(item.getProductId());
                itemVO.setProductName(item.getProductName());
                itemVO.setQuantity(item.getQuantity());
                itemVO.setEstimatedUnitPrice(item.getEstimatedUnitPrice());
                itemVO.setOrderedQuantity(item.getOrderedQuantity());
                itemVO.setRemark(item.getRemark());
                // productName 明细表里通常没有，需要关联 product 表补，见下方说明
                return itemVO;
            }).collect(Collectors.toList());
        }
        vo.setItems(itemVOList);
        return vo;
    }
}
