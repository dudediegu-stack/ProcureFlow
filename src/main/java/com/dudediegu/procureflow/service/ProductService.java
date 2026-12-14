package com.dudediegu.procureflow.service;

import com.dudediegu.procureflow.dto.CreateProductDTO;
import com.dudediegu.procureflow.entity.Product;
import com.dudediegu.procureflow.vo.CreateProductVO;
import com.dudediegu.procureflow.vo.PageVO;

public interface ProductService {

    CreateProductVO createProduct(CreateProductDTO createProductDTO);

    //商品订单的分页查询
    PageVO<Product> pageProducts(String code, String name, String category, Boolean enabled, Integer page, Integer size);
}
