package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PurchaseOrderItemMapper extends BaseMapper<OrderItem> {

    //按订单查全部明细，固定按 id 升序，保证发货/收货与前端展示的顺序稳定
    @Select("select * from pf_purchase_order_item where order_id = #{orderId} order by id asc")
    List<OrderItem> selectByOrderId(@Param("orderId") Long orderId);
}
