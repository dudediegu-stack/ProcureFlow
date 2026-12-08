package com.dudediegu.procureflow.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RoleMapper {

    //根据角色的名称来查询其id
    @Select("select id from pf_role where code = #{code}")
    Long selectIdByCode(String code);
}
