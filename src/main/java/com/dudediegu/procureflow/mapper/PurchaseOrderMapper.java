package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dudediegu.procureflow.entity.Order;
import com.dudediegu.procureflow.vo.PurchaseOrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

@Mapper
public interface PurchaseOrderMapper extends BaseMapper<Order> {

    //分页查询
    IPage<PurchaseOrderVO> selectOrderPage(IPage<PurchaseOrderVO> pageParam,
                                           @Param("keyword")String keyword,
                                           @Param("supplierId")Long supplierId,
                                           @Param("status")String status,
                                           @Param("purchaseRequestId")Long purchaseRequestId,
                                           @Param("createdFrom")LocalDate createdFrom,
                                           @Param("createdTo")LocalDate createdTo,
                                           @Param("creatorId")Long creatorId);



}
