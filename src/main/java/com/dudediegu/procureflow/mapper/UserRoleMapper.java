package com.dudediegu.procureflow.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserRoleMapper {

    //根据用户id删除所有相关的数据
    @Delete("delete from pf_user_role where user_id = #{userId}")
    int deleteByUserId(Long userId);

    //通过传入的用户id，和新的角色集合插入多条数据
    int insertBatch(@Param("userId") Long userId, @Param("roleIds") List<Long> roleIds);
}
