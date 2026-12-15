package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.entity.PurchaseRequestItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PurchaseRequestItemMapper extends BaseMapper<PurchaseRequestItem> {

    //根据request的id查询所有数据
    @Select("select * from pf_purchase_request_item where request_id = #{requestId}")
    List<PurchaseRequestItem> selectByRequestId(Long requestId);
}
