package com.dudediegu.procureflow.service.impl;

import com.dudediegu.procureflow.common.exception.BusinessBadRequestException;
import com.dudediegu.procureflow.dto.CreatePurchaseRequestDTO;
import com.dudediegu.procureflow.entity.Product;
import com.dudediegu.procureflow.entity.PurchaseRequest;
import com.dudediegu.procureflow.entity.PurchaseRequestItem;
import com.dudediegu.procureflow.entity.User;
import com.dudediegu.procureflow.mapper.ProductMapper;
import com.dudediegu.procureflow.mapper.PurchaseRequestItemMapper;
import com.dudediegu.procureflow.mapper.PurchaseRequestMapper;
import com.dudediegu.procureflow.mapper.UserMapper;
import com.dudediegu.procureflow.service.RequestService;
import com.dudediegu.procureflow.vo.PurchaseRequestVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.dudediegu.procureflow.common.constant.PurchaseRequestStatus.DRAFT;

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
        PurchaseRequestVO vo = new PurchaseRequestVO();
        vo.setId(purchaseRequest.getId());
        vo.setRequestNo(requestNo);
        vo.setStatus(purchaseRequest.getStatus().name());   // 枚举转字符串，见下方提醒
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
}
