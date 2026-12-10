package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.entity.Department;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DepartmentMapper extends BaseMapper<Department> {

    //根据id查询部门名称
    @Select("select name from pf_department where id = #{id}")
    String selectNameById(Long id);

    @Select("select count(*) from pf_department where name = #{name} ")
    Integer countByName1(String name);

    //按部门名称数行数，用于建号/建部门前的重复预检
    //注意：真正兜底的是唯一索引 uk_department_name，这里只是提前给前端一句人话提示
    @Select("<script>" +
            "SELECT COUNT(*) FROM pf_department WHERE name = #{name}" +
            "<if test='excludeId != null'> AND id != #{excludeId}</if>" +
            "</script>")
    int countByName2(@Param("name") String name, @Param("excludeId") Long excludeId);

    //根据父亲id,查父亲部门的父亲id
    @Select("select parent_id from pf_department where id = #{parentId}")
    Long selectParentIdById(Long parentId);



}
