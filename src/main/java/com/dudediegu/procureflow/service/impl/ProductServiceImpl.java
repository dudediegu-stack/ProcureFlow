package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dudediegu.procureflow.common.exception.BusinessBadRequestException;
import com.dudediegu.procureflow.common.exception.BusinessConflictException;
import com.dudediegu.procureflow.dto.CreateProductDTO;
import com.dudediegu.procureflow.entity.Product;
import com.dudediegu.procureflow.mapper.ProductMapper;
import com.dudediegu.procureflow.service.ProductService;
import com.dudediegu.procureflow.vo.CreateProductVO;
import com.dudediegu.procureflow.vo.PageVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    @Autowired
    private ProductMapper productMapper;

    //分页查询，每页最多100条
    private static final int MAX_PAGE_SIZE = 100;

    //admin和purchaser可以创建商品
    @Override
    public CreateProductVO createProduct(CreateProductDTO createProductDTO) {

        //1.编码重复返回409
        if(productMapper.countByCode(createProductDTO.getCode()) > 0) {
            throw new BusinessConflictException("该商品编码重复");
        }

        //2.将创建信息插入到表中
        Product product = new Product();
        BeanUtils.copyProperties(createProductDTO, product);
        // 并发兜底：第1步的"先查再插"在两个请求同时创建同一编码时会双双通过
        // （查的时候对方还没插入）。唯一索引 uk_product_code 是最后防线：
        // 撞索引时 MyBatis-Plus 把它翻译成 DuplicateKeyException，
        // 这里捕获后转成业务冲突——用户看到的仍是人话 409，而不是数据库报错。
        // 先查（友好提示，拦掉99%的重复）+ 索引兜底（拦住并发漏网的1%），双保险。
        try {
            productMapper.insert(product);
        } catch (DuplicateKeyException e) {
            throw new BusinessConflictException("商品编码已存在：" + createProductDTO.getCode());
        }

        //3.返回前端VO
        CreateProductVO createProductVO = new CreateProductVO();
        //这边配备了MyBatis所以那边插入，这边就已经自动生成商品的id了
        BeanUtils.copyProperties(product, createProductVO);

        return createProductVO;

    }

    @Override
    //商品订单的分页查询
    public PageVO<Product> pageProducts(String code, String name, String category, Boolean enabled, Integer page, Integer size) {
        //1.先确定好每页的数量
        int pageNum = (page == null || page < 1) ? 1 : page;
        int sizeNum = (size == null || size < 1) ? 10 : Math.min(size, MAX_PAGE_SIZE);

        //2.创建查询这一页
        IPage<Product> pageParam = new Page<>(pageNum,sizeNum);
        IPage<Product> result = productMapper.selectProductPage(pageParam,code,name,category,enabled);

        return PageVO.of(result);
    }
}
