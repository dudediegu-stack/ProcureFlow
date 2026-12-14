package com.dudediegu.procureflow.mapper;

import com.dudediegu.procureflow.vo.RoleVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RoleMapper {

    //根据角色的名称来查询其id
    @Select("select id from pf_role where code = #{code}")
    Long selectIdByCode(String code);

    //将整张表的code和name返回
    @Select("select code,name from pf_role")
    List<RoleVO> selectAll();
}
