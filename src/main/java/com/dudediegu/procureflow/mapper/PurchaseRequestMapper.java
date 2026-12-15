package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.common.constant.PurchaseRequestStatus;
import com.dudediegu.procureflow.entity.PurchaseRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PurchaseRequestMapper extends BaseMapper<PurchaseRequest> {

    //更新表的状态 DRAFT -> PENDING_APPROVAL
    @Update("update pf_purchase_request set status = #{toStatus} where id = #{requestId} and status = #{fromStatus}")
    int updateStatusIfMatch(@Param("requestId") Long requestId,
                            @Param("fromStatus") PurchaseRequestStatus fromStatus,
                            @Param("toStatus") PurchaseRequestStatus toStatus);
}
