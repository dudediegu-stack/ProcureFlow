package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.entity.Order;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PurchaseOrderMapper extends BaseMapper<Order> {
}
