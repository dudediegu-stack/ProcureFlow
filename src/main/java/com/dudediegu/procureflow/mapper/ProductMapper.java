package com.dudediegu.procureflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dudediegu.procureflow.entity.Product;
import com.dudediegu.procureflow.vo.CreateProductVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    //根据编码来查询是否有重复
    @Select("select count(*) from pf_product where code = #{code}")
    int countByCode(String code);

    //商品的分页查询
    IPage<Product> selectProductPage(IPage<Product> pageParam, @Param("code") String code,
                                     @Param("name")String name,
                                     @Param("category")String category,
                                     @Param("enabled")Boolean enabled);
}
