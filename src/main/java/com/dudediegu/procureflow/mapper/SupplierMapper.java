package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dudediegu.procureflow.entity.Supplier;
import com.dudediegu.procureflow.vo.SupplierVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SupplierMapper extends BaseMapper<Supplier> {

    //查找有没有重复的供应商
    @Select("select count(*) from pf_supplier where code = #{code}")
    int countByCode(String code);

    //分页查询
    IPage<SupplierVO> selectSupplierPage(Page<SupplierVO> supplierPage,
                                         @Param("keyWord") String keyWord,
                                         @Param("enabled") Boolean enabled);
}
