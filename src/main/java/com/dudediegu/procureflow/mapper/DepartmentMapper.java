package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dudediegu.procureflow.entity.Department;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DepartmentMapper extends BaseMapper<Department> {

    //根据id查询部门名称
    @Select("select name from pf_department where id = #{id}")
    String selectNameById(Long id);

    //按部门名称数行数，用于建号/建部门前的重复预检
    //注意：真正兜底的是唯一索引 uk_department_name，这里只是提前给前端一句人话提示
    @Select("select count(*) from pf_department where name = #{name}")
    Integer countByName(String name);



}
