package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dudediegu.procureflow.common.constant.PurchaseOrderStatus;
import com.dudediegu.procureflow.common.constant.PurchaseRequestStatus;
import com.dudediegu.procureflow.common.exception.BusinessBadRequestException;
import com.dudediegu.procureflow.common.exception.BusinessConflictException;
import com.dudediegu.procureflow.common.exception.BusinessNotFoundException;
import com.dudediegu.procureflow.dto.CreatePurchaseOrderDTO;
import com.dudediegu.procureflow.entity.*;
import com.dudediegu.procureflow.mapper.*;
import com.dudediegu.procureflow.service.OrderService;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.PurchaseOrderItemVO;
import com.dudediegu.procureflow.vo.PurchaseOrderVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.dudediegu.procureflow.common.constant.PurchaseOrderStatus.CREATED;
import static com.dudediegu.procureflow.common.constant.PurchaseRequestStatus.APPROVED;
import static com.dudediegu.procureflow.common.constant.PurchaseRequestStatus.ORDERED;
import static com.dudediegu.procureflow.common.constant.PurchaseRequestStatus.PARTIALLY_ORDERED;

@Slf4j
@Service
public class OrderServiceImpl implements OrderService {
    @Autowired
    private SupplierMapper supplierMapper;
    @Autowired
    private PurchaseRequestMapper purchaseRequestMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PurchaseRequestItemMapper purchaseRequestItemMapper;
    @Autowired
    private PurchaseOrderMapper purchaseOrderMapper;
    @Autowired
    private PurchaseOrderItemMapper purchaseOrderItemMapper;

    //定义一下每页最大条数
    private static final int MAX_PAGE_SIZE = 100;

    //创建订单
    @Override
    //目前逻辑最长的一个接口，四张表联动：
    //读 pf_supplier / pf_purchase_request / pf_purchase_request_item
    //写 pf_purchase_request_item（占用数量）、pf_purchase_order（主表）、pf_purchase_order_item（明细）、pf_purchase_request（推进状态）
    @Transactional(rollbackFor = Exception.class)
    public PurchaseOrderVO createOrder(CreatePurchaseOrderDTO createPurchaseOrderDTO, Long currentUserId) {
        //1.校验供应商：不存在404，存在但已停用409
        Supplier supplier = verifySupplier(createPurchaseOrderDTO.getSupplierId());

        //2.校验来源申请单：不存在404，状态不可下单409
        Long purchaseRequestId = createPurchaseOrderDTO.getPurchaseRequestId();
        PurchaseRequest purchaseRequest = verifyRequest(purchaseRequestId);
        if (purchaseRequest.getStatus() != APPROVED && purchaseRequest.getStatus() != PARTIALLY_ORDERED) {
            throw new BusinessConflictException("该申请单当前状态不可下单");
        }
        //采购员的数据视野是以状态为边界划的（APPROVED / PARTIALLY_ORDERED / ORDERED），


        //3.校验申请明细：先去重（纯内存）→ 再一次查库 → 比条数 → 比归属
        //顺序不能颠倒：selectBatchIds 底层是 IN，IN 会对重复 id 去重，
        //先查后去重会让"传了两条同一个 id"变成"查回来 1 条"，误判成明细不存在404。
        List<CreatePurchaseOrderDTO.OrderItemDTO> items = createPurchaseOrderDTO.getItems();
        List<Long> requestItemIds = items.stream()
                .map(CreatePurchaseOrderDTO.OrderItemDTO::getPurchaseRequestItemId)
                .collect(Collectors.toList());
        long distinctCount = requestItemIds.stream().distinct().count();
        if (distinctCount != items.size()) {
            throw new BusinessBadRequestException("同一张订单内不能重复选择同一条申请明细");
        }

        List<PurchaseRequestItem> purchaseRequestItems = purchaseRequestItemMapper.selectBatchIds(requestItemIds);
        if (purchaseRequestItems.size() != items.size()) {
            throw new BusinessNotFoundException("申请明细不存在，请检查后重试");
        }

        //归属校验：查出来的每条明细都必须挂在本次请求的申请单下，
        //否则前端可以把别的申请单的明细塞进这张订单，造成跨单污染
        boolean sameRequest = purchaseRequestItems.stream()
                .allMatch(item -> purchaseRequestId.equals(item.getRequestId()));
        if (!sameRequest) {
            throw new BusinessBadRequestException("存在不属于该申请单的明细");
        }

        //这份映射同时供后面三处使用：占用失败时拼错误提示、算总额取单价、写明细取商品快照
        Map<Long, PurchaseRequestItem> requestItemMap = purchaseRequestItems.stream()
                .collect(Collectors.toMap(PurchaseRequestItem::getId, Function.identity(), (a, b) -> a));

        //4.逐条原子占用申请明细的下单数量，并顺手算出订单总额
        //单价一律取申请明细里的预估价，不接受前端传价（见 CreatePurchaseOrderDTO 注释）
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (CreatePurchaseOrderDTO.OrderItemDTO item : items) {
            PurchaseRequestItem requestItem = requestItemMap.get(item.getPurchaseRequestItemId());
            int occupied = purchaseRequestItemMapper.updateOrderedQuantity(item.getQuantity(), requestItem.getId());
            if (occupied == 0) {
                //条件不成立 = 累计下单量会超过申请量，只要有一条失败整单回滚，一张订单都不生成
                int remaining = Math.max(requestItem.getQuantity() - requestItem.getOrderedQuantity(), 0);
                throw new BusinessConflictException(String.format(
                        "商品「%s」剩余可下单 %d 个，本次需要 %d 个",
                        requestItem.getProductName(), remaining, item.getQuantity()));
            }
            totalAmount = totalAmount.add(
                    requestItem.getEstimatedUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        //5.插订单主表 + 回填单号（先 insert 拿自增 id，再只更新 order_no 一个字段）
        Order order = insertOrder(purchaseRequestId, createPurchaseOrderDTO.getSupplierId(), CREATED,
                createPurchaseOrderDTO.getExpectedDate(), totalAmount, currentUserId,
                createPurchaseOrderDTO.getRemark());
        Long orderId = order.getId();

        Order orderNoUpdate = new Order();
        orderNoUpdate.setId(orderId);
        orderNoUpdate.setOrderNo("PO" + String.format("%06d", orderId));
        if (purchaseOrderMapper.updateById(orderNoUpdate) == 0) {
            throw new IllegalStateException("订单号回填失败，orderId=" + orderId);
        }

        //6.插订单明细：商品编码/名称/productId 与成交单价全部取自申请明细，做下单时刻的快照冻结
        //这张表是后续取消退量、分批发货、收货入库的唯一支点，不写就等于后面全做不了
        for (CreatePurchaseOrderDTO.OrderItemDTO item : items) {
            PurchaseRequestItem requestItem = requestItemMap.get(item.getPurchaseRequestItemId());
            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(orderId);
            orderItem.setPurchaseRequestItemId(requestItem.getId());
            orderItem.setProductId(requestItem.getProductId());
            orderItem.setProductCode(requestItem.getProductCode());
            orderItem.setProductName(requestItem.getProductName());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setUnitPrice(requestItem.getEstimatedUnitPrice());
            orderItem.setShippedQuantity(0);
            orderItem.setReceivedQuantity(0);
            purchaseOrderItemMapper.insert(orderItem);
        }

        //7.推进来源申请单的下单进度
        List<PurchaseRequestItem> latestItems = purchaseRequestItemMapper.selectByRequestId(purchaseRequestId);
        boolean allOrdered = latestItems.stream()
                .allMatch(item -> item.getOrderedQuantity() >= item.getQuantity());
        PurchaseRequestStatus targetStatus = allOrdered ? ORDERED : PARTIALLY_ORDERED;

        //用条件更新而不是 updateById：只允许从 APPROVED / PARTIALLY_ORDERED 往外推，
        //绝不能把别人刚推成的 ORDERED 踩回 PARTIALLY_ORDERED
        int moved = purchaseRequestMapper.updateOrderProgressStatus(purchaseRequestId, targetStatus);
        if (moved == 0) {
            //影响 0 行不是失败：要么已经是目标状态（幂等成功），要么并发方推得更靠前了（不该回退），只记日志
            log.info("申请单下单状态未推进（已是目标状态或被并发方先行推进），requestId={}，目标状态={}",
                    purchaseRequestId, targetStatus);
        }

        //8.组装返回：一律用库里的真实数据，不把请求体复读一遍
        return returnOrderVO(orderId, supplier, purchaseRequest,currentUserId);
    }

    @Override
    //分页查询订单
    public PageVO<PurchaseOrderVO> list(String keyword, Long supplierId, String status,
                                        Long purchaseRequestId, LocalDate createdFrom,
                                        LocalDate createdTo, Long creatorId, Integer page, Integer size) {
        //1. 页码兜底：page<1 → 1；size 用 Math.min(size, MAX_PAGE_SIZE)
        int pageNum = (page == null || page < 1) ? 1 : page;
        int sizeNum = (size == null || size < 1) ? 10 : Math.min(size, MAX_PAGE_SIZE);

        //2. status 非空 → PurchaseOrderStatus.valueOf(status)，catch IllegalArgumentException → 400
        if (!status.isBlank()) {
            try {
                PurchaseOrderStatus.valueOf(status);
            } catch (IllegalArgumentException e) {
                // 触发 400 错误，这里用你项目中自定义的异常（如 BusinessBadRequestException）替换
                throw new BusinessBadRequestException("无效的状态值: " + status);
            }
        }

        //3. createdFrom > createdTo → 400
        if (createdFrom != null && createdTo != null) {
            if(createdFrom.isAfter(createdTo)) {
                throw new BusinessBadRequestException("传入日期有问题");
            }
        }
        //4. 拼 Page 对象，调 mapper
        IPage<PurchaseOrderVO> pageParam = new Page<>(pageNum, sizeNum);
        IPage<PurchaseOrderVO> result = purchaseOrderMapper.selectOrderPage(pageParam,
                keyword,supplierId,status,purchaseRequestId,createdFrom,createdTo,creatorId);

        return PageVO.of(result);


    }

    @Override
    public PurchaseOrderVO detail(Long orderId,Long currentUserId) {
        //1. purchaseOrderMapper.selectById(orderId) 为 null → 404
        Order order = verifyOrder(orderId);

        //2. 组装返回：主单信息 + 供应商名 + 来源申请单号 + 创建人名 + 明细数组
        PurchaseOrderVO vo = returnOrderVO2(orderId);
        return vo;
    }

    //校验供应商是否存在且可下单，不存在404，已停用409
    private Supplier verifySupplier(Long supplierId) {
        Supplier supplier = supplierMapper.selectById(supplierId);
        if (supplier == null) {
            throw new BusinessNotFoundException("供应商不存在");
        }
        if (Boolean.FALSE.equals(supplier.getEnabled())) {
            throw new BusinessConflictException("该供应商已停用，不能下新单");
        }
        return supplier;
    }

    //校验来源申请单是否存在，不存在404
    private PurchaseRequest verifyRequest(Long requestId) {
        PurchaseRequest purchaseRequest = purchaseRequestMapper.selectById(requestId);
        if (purchaseRequest == null) {
            throw new BusinessNotFoundException("该申请单不存在");
        }
        return purchaseRequest;
    }

    //插入订单主表，返回带自增id的实体
    private Order insertOrder(Long purchaseRequestId,
                              Long supplierId,
                              PurchaseOrderStatus status,
                              LocalDate expectedDate,
                              BigDecimal totalAmount,
                              Long creatorId,
                              String remark) {
        Order order = new Order();
        order.setPurchaseRequestId(purchaseRequestId);
        order.setSupplierId(supplierId);
        order.setStatus(status);
        order.setExpectedDate(expectedDate);
        order.setTotalAmount(totalAmount);
        order.setRemark(remark);
        order.setCreatorId(creatorId);
        if (purchaseOrderMapper.insert(order) == 0) {
            throw new IllegalStateException("订单主表插入失败，purchaseRequestId=" + purchaseRequestId);
        }
        return order;
    }

    //组装返回vo：主单与明细都从库里查，供应商名与来源单号用校验阶段已经拿到的对象，不额外查库
    private PurchaseOrderVO returnOrderVO(Long orderId, Supplier supplier, PurchaseRequest purchaseRequest,Long currentUserId) {
        Order order = purchaseOrderMapper.selectById(orderId);
        PurchaseOrderVO purchaseOrderVO = new PurchaseOrderVO();
        BeanUtils.copyProperties(order, purchaseOrderVO);
        purchaseOrderVO.setSupplierName(supplier.getName());
        purchaseOrderVO.setRequestNo(purchaseRequest.getRequestNo());
        User user = userMapper.selectById(currentUserId);
        purchaseOrderVO.setCreatorName(user.getRealName());


        List<PurchaseOrderItemVO> itemVOs = new ArrayList<>();
        for (OrderItem orderItem : purchaseOrderItemMapper.selectByOrderId(orderId)) {
            PurchaseOrderItemVO itemVO = new PurchaseOrderItemVO();
            BeanUtils.copyProperties(orderItem, itemVO);
            itemVOs.add(itemVO);
        }
        purchaseOrderVO.setItems(itemVOs);
        purchaseOrderVO.setItemCount(itemVOs.size());

        return purchaseOrderVO;
    }

    //校验订单是否存在 -> 404
    private Order verifyOrder(Long orderId) {
        Order order = purchaseOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessNotFoundException("该订单不存在：" + orderId);
        }

        return order;
    }

    //组装返回vo2
    private PurchaseOrderVO returnOrderVO2(Long orderId){
        Order order = purchaseOrderMapper.selectById(orderId);
        PurchaseRequest purchaseRequest = purchaseRequestMapper.selectById(order.getPurchaseRequestId());
        User user = userMapper.selectById(order.getCreatorId());
        Supplier supplier = supplierMapper.selectById(order.getSupplierId());

        PurchaseOrderVO vo = new PurchaseOrderVO();
        vo.setId(orderId);
        vo.setOrderNo(order.getOrderNo());
        vo.setPurchaseRequestId(order.getPurchaseRequestId());
        vo.setRequestNo(purchaseRequest.getRequestNo());
        vo.setSupplierId(order.getSupplierId());
        vo.setSupplierName(supplier.getName());
        vo.setStatus(order.getStatus());
        vo.setExpectedDate(order.getExpectedDate());
        vo.setTotalAmount(order.getTotalAmount());

        vo.setCreatorId(order.getCreatorId());
        vo.setCreatorName(user.getRealName());

        List<PurchaseOrderItemVO> itemVOs = new ArrayList<>();
        for (OrderItem orderItem : purchaseOrderItemMapper.selectByOrderId(orderId)) {
            PurchaseOrderItemVO itemVO = new PurchaseOrderItemVO();
            BeanUtils.copyProperties(orderItem, itemVO);
            itemVOs.add(itemVO);
        }
        vo.setItems(itemVOs);
        vo.setItemCount(itemVOs.size());

        vo.setCreatedAt(order.getCreatedAt());
        vo.setUpdatedAt(order.getUpdatedAt());

        return vo;
    }
}
