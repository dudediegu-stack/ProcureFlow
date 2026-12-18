package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dudediegu.procureflow.common.constant.ApprovalHistoryActionConstant;
import com.dudediegu.procureflow.common.constant.PurchaseRequestStatus;
import com.dudediegu.procureflow.common.constant.RolesConstant;
import com.dudediegu.procureflow.common.exception.BusinessBadRequestException;
import com.dudediegu.procureflow.common.exception.BusinessConflictException;
import com.dudediegu.procureflow.common.exception.BusinessNotFoundException;
import com.dudediegu.procureflow.dto.*;
import com.dudediegu.procureflow.entity.*;
import com.dudediegu.procureflow.mapper.*;
import com.dudediegu.procureflow.service.RequestService;
import com.dudediegu.procureflow.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;



import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import static com.dudediegu.procureflow.common.constant.PurchaseRequestStatus.*;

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


    private static final int MAX_PAGE_SIZE = 100;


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
            throw new BusinessConflictException("申请单状态异常请刷新重试！");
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
        PurchaseRequest newPurchaseRequest = purchaseRequestMapper.selectById(requestId);
        PurchaseRequestVO purchaseRequestVO = buildPurchaseRequestVO(newPurchaseRequest, purchaseRequestItems,PENDING_APPROVAL);
        return purchaseRequestVO;

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    //同意草稿单
    public PurchaseRequestVO approve(Long requestId,ApproveRequestDTO approveRequestDTO,Long currentUserId) {
        //1.先看申请单存不存在，不存在抛404；
        PurchaseRequest purchaseRequest = purchaseRequestMapper.selectById(requestId);
        if(purchaseRequest == null) {
            throw new BusinessNotFoundException("该申请单不存在");
        }
        //2.跨部门审批的经理抛403
        User user = userMapper.selectById(currentUserId);
        if(!user.getDepartmentId().equals(purchaseRequest.getDepartmentId())) {
            throw new AccessDeniedException("当前操作存在水平越权行为，已驳回");
        }
        //3.状态不是PENDING_APPROVAL，抛409；
        PurchaseRequestStatus status = purchaseRequest.getStatus();
        if(status != PENDING_APPROVAL){
            throw new BusinessConflictException("当前申请单状态异常");
        }

        //4.确认无误后，历史表里新插一个，状态为APPROVE
        int success = insertApprovalHistory(requestId, ApprovalHistoryActionConstant.APPROVAL_HISTORY_APPROVE, PENDING_APPROVAL,
                APPROVED, currentUserId, approveRequestDTO.getComment());

        //4.1没插入成功就说申请单异常，管他呢
        if(success == 0){
            throw new BusinessConflictException("申请单状态异常，历史申请单插入失败");
        }

        //5.同时改request的状态，status -> APPROVED
        int success2 = purchaseRequestMapper.updateStatusIfMatch(requestId, PENDING_APPROVAL, APPROVED);
        if(success2 == 0){
            //6.并发竞争失败抛409；
            throw new BusinessConflictException("申请单状态异常，申请单状态修改失败");
        }

        //7.组装返回vo
        PurchaseRequest newPurchaseRequest = purchaseRequestMapper.selectById(requestId);
        List<PurchaseRequestItem> purchaseRequestItems = purchaseRequestItemMapper.selectByRequestId(requestId);
        PurchaseRequestVO purchaseRequestVO = buildPurchaseRequestVO(newPurchaseRequest, purchaseRequestItems, APPROVED);
        return purchaseRequestVO;


    }

    @Override
    //拒绝草稿单
    @Transactional(rollbackFor = Exception.class)
    public PurchaseRequestVO reject(Long requestId, RejectRequestDTO rejectRequestDTO, Long currentUserId) {
        //和上面逻辑差不多，属于双生接口
        //1.先看申请单存不存在，不存在抛404；
        PurchaseRequest purchaseRequest = purchaseRequestMapper.selectById(requestId);
        if(purchaseRequest == null) {
            throw new BusinessNotFoundException("该申请单不存在");
        }
        //2.跨部门审批的经理抛403
        User user = userMapper.selectById(currentUserId);
        if(!user.getDepartmentId().equals(purchaseRequest.getDepartmentId()) ) {
            throw new AccessDeniedException("当前操作存在水平越权行为，已驳回");
        }
        //3.状态不是PENDING_APPROVAL，抛409；
        PurchaseRequestStatus status = purchaseRequest.getStatus();
        if(status != PENDING_APPROVAL){
            throw new BusinessConflictException("当前申请单状态异常");
        }

        //4.确认无误后，历史表里新插一个，状态为REJECT
        int success = insertApprovalHistory(requestId, ApprovalHistoryActionConstant.APPROVAL_HISTORY_REJECT, PENDING_APPROVAL,
                REJECTED, currentUserId, rejectRequestDTO.getComment());

        //4.1没插入成功就说申请单异常，管他呢
        if(success == 0){
            throw new BusinessConflictException("申请单状态异常，历史申请单插入失败");
        }

        //5.同时改request的状态，status -> REJECT
        int success2 = purchaseRequestMapper.updateStatusIfMatch(requestId, PENDING_APPROVAL, REJECTED);
        if(success2 == 0){
            //6.并发竞争失败抛409；
            throw new BusinessConflictException("申请单状态异常，申请单状态修改失败");
        }

        //7.组装返回vo
        PurchaseRequest newPurchaseRequest = purchaseRequestMapper.selectById(requestId);
        List<PurchaseRequestItem> purchaseRequestItems = purchaseRequestItemMapper.selectByRequestId(requestId);
        PurchaseRequestVO purchaseRequestVO = buildPurchaseRequestVO(newPurchaseRequest, purchaseRequestItems, REJECTED);
        return purchaseRequestVO;

        //逻辑基本一模一样，三分钟就写完了最爽的一个接口


    }

    @Override
    //修改草稿单
    @Transactional(rollbackFor = Exception.class)
    public PurchaseRequestVO updateRequest(Long requestId, UpdatePurchaseRequestDTO updatePurchaseRequestDTO, Long currentUserId) {
        //1.单不存在，抛404
        PurchaseRequest purchaseRequest = purchaseRequestMapper.selectById(requestId);
        if(purchaseRequest == null) {
            throw new BusinessNotFoundException("该申请单不存在");
        }
        //2.改别人的单403
        if(!purchaseRequest.getApplicantId().equals(currentUserId)) {
            throw new AccessDeniedException("当前权限不足，无法操作");
        }
        //3.申请单的状态不是DRAFT REJECTED 抛409
        if(purchaseRequest.getStatus() != DRAFT && purchaseRequest.getStatus() != REJECTED) {
            throw new BusinessConflictException("当前申请单状态错误，请重新操作");
        }

        //4.更改申请表的状态统一回归到DRAFT上
        int success = purchaseRequestMapper.updateDraftContentIfEditable(requestId, updatePurchaseRequestDTO.getReason(), updatePurchaseRequestDTO.getExpectedDate());

        if(success == 0){
            throw new BusinessConflictException("申请单状态错误，请重新核对");
        }

        //5.审查明细单是否合法
        //5.1 明细去重校验：items 里 productId 重复 → 400（同一种商品写两行没有业务意义，
        List<UpdatePurchaseRequestDTO.PurchaseRequestItemDTO> newItems = updatePurchaseRequestDTO.getItems();
        List<Long> productIds = newItems.stream().map(UpdatePurchaseRequestDTO.PurchaseRequestItemDTO::getProductId)
                .collect(Collectors.toList());

        if (productIds.size() != productIds.stream().distinct().count()) {
            throw new BusinessBadRequestException("商品重复，请重新上传");
        }

        //5.2 商品校验：把 items 的 productId 收集起来一次查库,内部已经校验
        Map<Long, Product> productMap = verifyItem(productIds);
        //5.3根据requestId查到明细表中的原数据，和这次的productId一一比对
        //算出新增的，删除的，更新的，不变的就不管它了，让后一一操作
        //卧槽这个接口中最复杂的一部分
        //5.3.1删除没有的
        List<PurchaseRequestItem> oldItems = purchaseRequestItemMapper.selectByRequestId(requestId);
        //拿旧的里面的商品ids
        Map<Long, PurchaseRequestItem> oldItemMap =
                oldItems.stream().collect(Collectors.toMap(PurchaseRequestItem::getProductId, item -> item, (a, b) -> a));
        Set<Long> newProductIds = newItems.stream().map(UpdatePurchaseRequestDTO.PurchaseRequestItemDTO::getProductId).collect(Collectors.toSet());

        List<Long> toDeleteItem = oldItems.stream().filter(old -> !newProductIds.contains(old.getProductId()))
                .map(PurchaseRequestItem::getId).collect(Collectors.toList());
        if(!toDeleteItem.isEmpty() ) {
            purchaseRequestItemMapper.deleteByIds(toDeleteItem);
        }

        //5.3.2 待新增和待更新
        List<PurchaseRequestItem> toInsertList = new ArrayList<>();
        List<PurchaseRequestItem> toUpdateList = new ArrayList<>();

        for (UpdatePurchaseRequestDTO.PurchaseRequestItemDTO itemDTO : newItems) {
            Product product = productMap.get(itemDTO.getProductId());   // 4.2 已校验存在且在售，必不为 null
            PurchaseRequestItem oldItem = oldItemMap.get(itemDTO.getProductId());

            if (oldItem == null) {
                // 新增：需要补齐 productCode / productName 快照
                PurchaseRequestItem newItem = new PurchaseRequestItem();
                newItem.setRequestId(requestId);
                newItem.setProductId(product.getId());
                newItem.setProductCode(product.getCode());
                newItem.setProductName(product.getName());
                newItem.setQuantity(itemDTO.getQuantity());
                newItem.setEstimatedUnitPrice(itemDTO.getEstimatedUnitPrice());
                newItem.setOrderedQuantity(0);                          // 尚未下单
                newItem.setRemark(itemDTO.getRemark());
                toInsertList.add(newItem);
            } else {
                // 更新：字段完全一致则跳过，省一次 SQL
                boolean unchanged = Objects.equals(oldItem.getQuantity(), itemDTO.getQuantity())
                        && oldItem.getEstimatedUnitPrice() != null
                        && oldItem.getEstimatedUnitPrice().compareTo(itemDTO.getEstimatedUnitPrice()) == 0
                        && Objects.equals(oldItem.getRemark(), itemDTO.getRemark());
                if (unchanged) {
                    continue;
                }
                // 注意：用旧记录的 id 做主键，只覆盖可变字段
                oldItem.setQuantity(itemDTO.getQuantity());
                oldItem.setEstimatedUnitPrice(itemDTO.getEstimatedUnitPrice());
                oldItem.setRemark(itemDTO.getRemark());
                // productCode / productName 是下单时的快照，商品改名了也不回写，保持历史一致性
                toUpdateList.add(oldItem);
            }
        }

        // 批量插入（BaseMapper 没有批量方法，逐条 insert；量大可换自定义 foreach SQL）
        toInsertList.forEach(purchaseRequestItemMapper::insert);
        // 批量更新
        toUpdateList.forEach(purchaseRequestItemMapper::updateById);

        //6.组装返回vo
        //重新查一次明细
        PurchaseRequest newPurchaseRequest = purchaseRequestMapper.selectById(requestId);
        List<PurchaseRequestItem> finalItems = purchaseRequestItemMapper.selectByRequestId(requestId);
        PurchaseRequestVO purchaseRequestVO = buildPurchaseRequestVO(newPurchaseRequest, finalItems, DRAFT);
        return purchaseRequestVO;
    }

    @Override
    //查看我的明细
    public PurchaseRequestVO viewItem(Long requestId, Long currentUserId) {
        //1.查主单看存不存在 不存在 -> 404
        PurchaseRequest purchaseRequest = purchaseRequestMapper.selectById(requestId);
        if(purchaseRequest == null) {
            throw new BusinessNotFoundException("当前申请单不存在");
        }
        //2.拿当前操作者的角色列表，看该单其可不可见  不可见 -> 404;
        List<RoleVO> roleVOS = userMapper.selectByUserId(currentUserId);
        Long departmentId = userMapper.selectDepartmentIdByUserId(currentUserId);
        LambdaQueryWrapper<PurchaseRequest> queryWrapper = new LambdaQueryWrapper<>();
        //2.1先把申请单的id相等匹配上
        queryWrapper.eq(PurchaseRequest::getId, requestId);
        //2.2拼一下sql语句
        applyVision(queryWrapper,roleVOS,currentUserId,departmentId);

        PurchaseRequest purchaseRequest1 = purchaseRequestMapper.selectOne(queryWrapper);
        //2.3根据拼的sql看当前账号操作者有没有权限看这个明细，没有的话抛404
        if(purchaseRequest1 == null) {
            throw new BusinessNotFoundException("当前权限不足，无权查看");
        }


        //3.查明细,直接用以前的方法
        //读路径不做商品校验：停用/下架是写路径（创建/提交/编辑）的拦截，
        //历史单据里含已停用商品也必须能看，否则员工连自己的单都打不开
        List<PurchaseRequestItem> purchaseRequestItems = purchaseRequestItemMapper.selectByRequestId(requestId);


        //4.查申请人姓名和部门名，优化成一条sql
        //查的是"这张单的申请人"的姓名和部门（用主单快照），不是当前登录人自己的
        RequestOwnerVO userAndDepartmentName = purchaseRequestMapper.getByUserIdAndDepartmentId(
                purchaseRequest.getApplicantId(), purchaseRequest.getDepartmentId());


        //5.组装vo,这里注意传的参数从哪里取，而且这次的vo和之前多了两个字段，即上面查出来的
        //虽然这里没动request，但还是重新返回一下意思意思吧
        PurchaseRequest newPurchaseRequest = purchaseRequestMapper.selectById(requestId);
        PurchaseRequestVO vo = buildPurchaseRequestVO(newPurchaseRequest, purchaseRequestItems, newPurchaseRequest.getStatus());
        vo.setUserName(userAndDepartmentName.getUserName());
        vo.setDepartmentName(userAndDepartmentName.getDepartmentName());
        return vo;

    }

    @Override
    //分页查询
    public PageVO<PurchaseRequestItemVO> list(String    keyword,
                                              String    status,
                                              Long      departmentId,
                                              Long      applicantId,
                                              LocalDate createdFrom,
                                              LocalDate createdTo,
                                              Integer   page,
                                              Integer   size,
                                              Long      currentUserId) {
        //1.先判断页数
        int pageNum = (page == null || page < 1) ? 1 : page;
        int pageSize = (size == null || size < 1) ? 10 : Math.min(size,MAX_PAGE_SIZE);

        //2.如果status不是传的枚举状态，抛非法400
        if(status != null){
            try {
                PurchaseRequestStatus.valueOf(status);
            } catch (IllegalArgumentException e) {
                throw new BusinessBadRequestException("当前状态不合法");
            }
        }
        //3.其他角色默认查本部门的，如果departmentId不为空只有admin和purchaser可以用，否则报403；
        List<RoleVO> roleVOS = userMapper.selectByUserId(currentUserId);
        Set<String> roleCodes = roleVOS.stream().map(RoleVO::getCode).collect(Collectors.toSet());
        Long currentDepartmentId = userMapper.selectDepartmentIdByUserId(currentUserId);
        //4.applicantId 同上

        boolean isAdmin     = roleCodes.contains(RolesConstant.ROLES_ADMIN);
        boolean isEmployee  = roleCodes.contains(RolesConstant.ROLES_EMPLOYEE);
        boolean isManager   = roleCodes.contains(RolesConstant.ROLES_MANAGER);
        boolean isPurchaser = roleCodes.contains(RolesConstant.ROLES_PURCHASER);
        if(!isAdmin && !isPurchaser){
            if(departmentId != null || applicantId != null){
                throw new AccessDeniedException("老弟你权限够吗，你就查询？？？");
            }
        }


        //5.createdFrom createdTo应该是闭区间，否则报非法400；
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new BusinessBadRequestException("老弟检查一下时间");
        }

        //6.单页最大不超过100条
        IPage<?> pageParam = new Page<>(pageNum, pageSize);
        IPage<PurchaseRequestItemVO> result = purchaseRequestMapper.selectRequestPage(
                pageParam,
                keyword,
                status,
                departmentId,
                applicantId,
                createdFrom,
                createdTo,
                isAdmin,
                isEmployee,
                isManager,
                isPurchaser,
                currentUserId,
                currentDepartmentId
        );
        return PageVO.of(result);

    }

    @Override
    //撤销接口
    @Transactional(rollbackFor = Exception.class)
    public PurchaseRequestVO cancel(Long requestId, CancelRequestDTO cancelRequestDTO, Long currentUserId) {
        //1.request不存在 404
        PurchaseRequest purchaseRequest = purchaseRequestMapper.selectById(requestId);
        if(purchaseRequest == null) {
            throw new BusinessNotFoundException("当前申请单不存在");
        }
        //2.操作人id不同403
        if(!purchaseRequest.getApplicantId().equals(currentUserId)) {
            throw new AccessDeniedException("当前操作人权限不足，请重新操作");
        }

        //3.状态不在{DRAFT, PENDING_APPROVAL, APPROVED} 409
        PurchaseRequestStatus status = purchaseRequest.getStatus();
        if(!CANCEL_STATUS().contains(status)){
            throw new BusinessConflictException("当前状态不允许取消");
        }


        //4.更新数据库，改requestId的status为CANCELLED
        //同步更新历史表，当status一开始为DRAFT时不进历史表，其他两种状态进历史表改action为CANCEL
        if(status != DRAFT){
            int insert = insertApprovalHistory(requestId, ApprovalHistoryActionConstant.APPROVAL_HISTORY_CANCEL,
                    purchaseRequest.getStatus(), CANCELLED, currentUserId, cancelRequestDTO.getReason());
            if(insert == 0){
                throw new BusinessBadRequestException("当前操作失败");
            }
        }

        //修改主表request;
        int i = purchaseRequestMapper.updateStatusIfMatch(requestId, purchaseRequest.getStatus(), CANCELLED);
        if(i == 0){
            throw new BusinessConflictException("当前操作失败");
        }

        //5.封装返回vo
        //注意，这里主表已经变了，要重新返回一个
        PurchaseRequest newPurchaseRequest = purchaseRequestMapper.selectById(requestId);
        List<PurchaseRequestItem> purchaseRequestItems = purchaseRequestItemMapper.selectByRequestId(requestId);
        PurchaseRequestVO vo = buildPurchaseRequestVO(newPurchaseRequest, purchaseRequestItems, CANCELLED);
        addUserAndDepartmentName(vo,currentUserId,newPurchaseRequest.getDepartmentId());
        return vo;
    }

    @Override
    //查看历史表里的数据
    public List<ApprovalHistoryVO> viewHistory(Long requestId, Long currentUserId) {
        //1.request不存在 404
        PurchaseRequest purchaseRequest = purchaseRequestMapper.selectById(requestId);
        if(purchaseRequest == null) {
            throw new BusinessNotFoundException("当前申请单不存在");
        }

        //2.先判断这个request有没有权限看，有的话也能看相应的历史表
        LambdaQueryWrapper<PurchaseRequest> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(PurchaseRequest::getId, requestId);
        List<RoleVO> roleVOS = userMapper.selectByUserId(currentUserId);
        Long departmentId = userMapper.selectDepartmentIdByUserId(currentUserId);
        applyVision(queryWrapper,roleVOS,currentUserId,departmentId);

        //这个应该也抛404，要不然就知道里面有没有数据了
        PurchaseRequest purchaseRequest1 = purchaseRequestMapper.selectOne(queryWrapper);
        if(purchaseRequest1 == null) {
            throw new BusinessNotFoundException("请求出错");
        }

        //3.有权限的话，再去查历史表
        List<ApprovalHistoryVO> approvalHistoryVOS = approvalHistoryMapper.selectApprovalHistoryByRequestId(requestId);

        return approvalHistoryVOS;

    }


    private PurchaseRequestVO buildPurchaseRequestVO(PurchaseRequest purchaseRequest,
                                                     List<PurchaseRequestItem> items, PurchaseRequestStatus status) {
        PurchaseRequestVO vo = new PurchaseRequestVO();
        vo.setId(purchaseRequest.getId());
        vo.setRequestNo(purchaseRequest.getRequestNo());
        // 枚举转字符串，如果实体里 status 已经是 String 就去掉 .name()
        vo.setStatus(status);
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

    //修改历史表的状态
    private int insertApprovalHistory(Long requestId,String action,PurchaseRequestStatus fromStatus,
    PurchaseRequestStatus toStatus,Long operatorId,String comment){
        ApprovalHistory approvalHistory = new ApprovalHistory();
        approvalHistory.setRequestId(requestId);
        approvalHistory.setAction(action);
        approvalHistory.setFromStatus(fromStatus);
        approvalHistory.setToStatus(toStatus);
        approvalHistory.setOperatorId(operatorId);
        approvalHistory.setComment(comment);
        int insert = approvalHistoryMapper.insert(approvalHistory);
        return insert;
    }

    //判断视野
    private void applyVision(LambdaQueryWrapper<PurchaseRequest> queryWrapper, List<RoleVO> roleVOS, Long currentUserId, Long departmentId) {
        //1.如果角色里有admin不用拼了，直接就能看
        List<String> roleCodes = roleVOS.stream().map(RoleVO::getCode).collect(Collectors.toList());
        if(roleCodes.contains(RolesConstant.ROLES_ADMIN)){
            return;
        }

        //2.我要开始拼条件了
        //外面已经拼了一个申请单的id接下来要用and
        queryWrapper.and(w -> {
            //作为一个开关，防止最后什么角色都没命中，却看到了信息
            boolean first = true;
            if(roleCodes.contains(RolesConstant.ROLES_EMPLOYEE)){
                //这个只能看id是自己的全部状态
                w.or(vision -> vision.eq(PurchaseRequest::getApplicantId, currentUserId));
                first = false;
            }

            if(roleCodes.contains(RolesConstant.ROLES_MANAGER)){
                //自己的单全部状态可看；本部门的单只能看非DRAFT（自己的草稿例外）
                //注意："本部门"和"非草稿"是 AND 关系，必须嵌套在一个 or 分支里，
                //拆成两个平行 or 会让经理看到全公司的非草稿单（视野击穿）
                w.or(vision -> vision.eq(PurchaseRequest::getApplicantId, currentUserId));
                w.or(vision -> vision.eq(PurchaseRequest::getDepartmentId, departmentId)
                        .and(inner -> inner.ne(PurchaseRequest::getStatus, DRAFT)
                                .or().eq(PurchaseRequest::getApplicantId, currentUserId)));
                first = false;
            }

            if(roleCodes.contains(RolesConstant.ROLES_PURCHASER)){
                //这个可以看其他的三种状态APPROVED PARTIALLY_ORDERED,
                //    ORDERED
                w.or(vision -> vision.in(PurchaseRequest::getStatus,APPROVED,PARTIALLY_ORDERED ,ORDERED));
                first = false;
            }

            //如果三种状态都没命中，拼一个错误的条件，防止没资格的人看到信息
            if(first){
                w.apply("1 = 0");
            }
        });
    }

    public static final Set<PurchaseRequestStatus> CANCEL_STATUS(){
        Set<PurchaseRequestStatus> CANCEL = Set.of(DRAFT,
                PENDING_APPROVAL,
                APPROVED);
        return CANCEL;
    }


    //vo返回加名字和部门名
    private void addUserAndDepartmentName(PurchaseRequestVO vo,Long userId,Long departmentId){
        RequestOwnerVO userAndDept = purchaseRequestMapper.getByUserIdAndDepartmentId(userId,departmentId);
        vo.setUserName(userAndDept.getUserName());
        vo.setDepartmentName(userAndDept.getDepartmentName());
    }


}
