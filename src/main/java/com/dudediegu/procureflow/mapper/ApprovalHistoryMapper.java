package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.entity.ApprovalHistory;
import com.dudediegu.procureflow.vo.ApprovalHistoryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApprovalHistoryMapper extends BaseMapper<ApprovalHistory> {


    //根据id查找历史表
    @Select("select * from pf_approval_history where request_id = #{requestId}")
    ApprovalHistory selectByRequestId(Long requestId);

    //根据id查所有信息，加操作人的名字

    @Select("select h.*,u.real_name as operatorName from pf_approval_history as h " +
            "left join pf_user as u on u.id = h.operator_id " +
            "where h.request_id = #{requestId} " +
            "ORDER BY h.id ASC  ")
    List<ApprovalHistoryVO> selectApprovalHistoryByRequestId(Long requestId);
}
