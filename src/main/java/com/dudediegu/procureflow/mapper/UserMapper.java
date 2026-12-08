package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.vo.DepartmentVO;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {


    //根据用户id查询一个或多个职位
    @Select("select r.code,r.name from pf_role r join pf_user_role ur on ur.role_id = r.id where ur.user_id = #{userId}")
    List<RoleVO> selectByUserId(Long userId);

    //根据用户id查询所属部门（登录响应用，同样一条 JOIN，不在 Java 里循环查）
    @Select("select d.id, d.name from pf_department d join pf_user u on u.department_id = d.id where u.id = #{userId}")
    DepartmentVO selectDepartmentByUserId(Long userId);

    //「这个人存不存在」「他在职吗」不要单独写 count/status 查询，
    //BaseMapper 的 selectById 拿到实体后一次就能回答两个问题，
    //写两条 SQL 就是同一行数据查两遍


}
