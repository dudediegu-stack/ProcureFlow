package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.entity.ApprovalHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ApprovalHistoryMapper extends BaseMapper<ApprovalHistory> {


    //根据id查找历史表
    @Select("select * from pf_approval_history where request_id = #{requestId}")
    ApprovalHistory selectByRequestId(Long requestId);
}
