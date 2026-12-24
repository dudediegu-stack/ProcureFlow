package com.dudediegu.procureflow.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dudediegu.procureflow.dto.CreateSupplierDTO;
import com.dudediegu.procureflow.dto.UpdateSupplierDTO;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.SupplierVO;

import java.util.List;

public interface SupplierService {

    //添加供应商信息
    SupplierVO addSupplier(CreateSupplierDTO createSupplierDTO);

    //分页查询
    PageVO<SupplierVO> getAllSuppliers(String keyword, Boolean enabled, Integer page, Integer size);

    //获得供应商详情
    SupplierVO getSupplierById(Long supplierId);

    //更新供应商这个表
    SupplierVO updateSupplier(Long supplierId, UpdateSupplierDTO updateSupplierDTO);
}
