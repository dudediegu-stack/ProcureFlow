package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.dto.CreateProductDTO;
import com.dudediegu.procureflow.entity.Product;
import com.dudediegu.procureflow.service.ProductService;
import com.dudediegu.procureflow.vo.CreateProductVO;
import com.dudediegu.procureflow.vo.PageVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/products")
public class ProductController {
    @Autowired
    private ProductService productService;

    //创建公司的采购用品，权限为admin和purchaser可以创建订单
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PURCHASER')")
    public Result<CreateProductVO> createProduct(@Valid @RequestBody CreateProductDTO createProductDTO) {
        CreateProductVO createProductVO = productService.createProduct(createProductDTO);
        return Result.success(createProductVO);
    }

    //分页查询
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PURCHASER')")
    public Result<PageVO<Product>> pageProducts(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size
    ){

        PageVO<Product> product = productService.pageProducts(code,name,category,enabled,page,size);
        return Result.success(product);
    }
}
