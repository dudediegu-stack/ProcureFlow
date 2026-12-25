package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dudediegu.procureflow.common.constant.PurchaseRequestStatus;
import com.dudediegu.procureflow.entity.PurchaseRequest;
import com.dudediegu.procureflow.vo.PurchaseRequestItemVO;
import com.dudediegu.procureflow.vo.RequestOwnerVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;

@Mapper
public interface PurchaseRequestMapper extends BaseMapper<PurchaseRequest> {

    //更新表的状态 DRAFT -> PENDING_APPROVAL
    @Update("update pf_purchase_request set status = #{toStatus} where id = #{requestId} and status = #{fromStatus}")
    int updateStatusIfMatch(@Param("requestId") Long requestId,
                            @Param("fromStatus") PurchaseRequestStatus fromStatus,
                            @Param("toStatus") PurchaseRequestStatus toStatus);

    //下单后推进下单进度：只允许从"可下单"的两个状态往外推，防止把 ORDERED 踩回 PARTIALLY_ORDERED
    //影响 0 行不算失败（并发方已推进或已是目标状态），调用处只记日志
    @Update("update pf_purchase_request set status = #{toStatus} " +
            "where id = #{requestId} and status in ('APPROVED','PARTIALLY_ORDERED')")
    int updateOrderProgressStatus(@Param("requestId") Long requestId,
                                  @Param("toStatus") PurchaseRequestStatus toStatus);

    //更新操作，DRAFT REJECTED -> DRAFT
    @Update("update pf_purchase_request set reason=#{reason}, expected_date=#{expectedDate}, status='DRAFT' " +
            "where id=#{requestId} and status in ('DRAFT','REJECTED')")
    int updateDraftContentIfEditable(@Param("requestId") Long requestId,
                                     @Param("reason") String reason,
                                     @Param("expectedDate") LocalDate expectedDate);

    //返回操作者的名字和部门名
    @Select("""
        SELECT 
            (SELECT real_name FROM pf_user WHERE id = #{userId}) AS userName,
            (SELECT name FROM pf_department WHERE id = #{departmentId}) AS departmentName
        """)
    RequestOwnerVO getByUserIdAndDepartmentId(@Param("userId") Long userId,
                               @Param("departmentId") Long departmentId);


    //分页查询，需要权限视野
    IPage<PurchaseRequestItemVO> selectRequestPage(IPage<?> page,
                                                   @Param("keyword") String keyword,
                                                   @Param("status") String status,
                                                   @Param("departmentId") Long departmentId,
                                                   @Param("applicantId") Long applicantId,
                                                   @Param("createdFrom") LocalDate createdFrom,
                                                   @Param("createdTo") LocalDate createdTo,
                                                   @Param("admin") boolean admin,
                                                   @Param("employee") boolean employee,
                                                   @Param("manager") boolean manager,
                                                   @Param("purchaser") boolean purchaser,
                                                   @Param("currentUserId") Long currentUserId,
                                                   @Param("currentDeptId") Long currentDeptId
    );
}
