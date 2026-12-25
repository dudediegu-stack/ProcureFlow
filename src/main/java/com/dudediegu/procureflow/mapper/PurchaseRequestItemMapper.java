package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.entity.PurchaseRequestItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface PurchaseRequestItemMapper extends BaseMapper<PurchaseRequestItem> {

    //根据request的id查询所有数据
    @Select("select * from pf_purchase_request_item where request_id = #{requestId}")
    List<PurchaseRequestItem> selectByRequestId(Long requestId);

    //修改明细里的ordered_quantity
    @Update("update pf_purchase_request_item set ordered_quantity = ordered_quantity + #{num} " +
            "where id = #{requestItemId} and ordered_quantity + #{num} <= quantity")
    int updateOrderedQuantity(@Param("num") int num,@Param("requestItemId") Long requestItemId);
}
