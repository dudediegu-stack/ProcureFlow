package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.dto.CreateSupplierDTO;
import com.dudediegu.procureflow.dto.UpdateSupplierDTO;
import com.dudediegu.procureflow.service.SupplierService;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.SupplierVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;



@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    @Autowired
    private SupplierService supplierService;

    //1.给供应商建档案
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PURCHASER')")
    public Result<SupplierVO> addSupplier(@RequestBody @Valid CreateSupplierDTO createSupplierDTO) {
        SupplierVO vo = supplierService.addSupplier(createSupplierDTO);
        return Result.success(vo);
    }

    //2.分页查询供应商接口
    //供应商的信息还是admin和purchaser
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PURCHASER')")
    public Result<PageVO<SupplierVO>> getAllSuppliers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        PageVO<SupplierVO> listVO = supplierService.getAllSuppliers(keyword,enabled,page,size);
        return Result.success(listVO);
    }

    //3.展示供应商详情
    @GetMapping("/{supplierId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PURCHASER')")
    public Result<SupplierVO> getSupplierById(@PathVariable Long supplierId) {
        SupplierVO vo = supplierService.getSupplierById(supplierId);
        return Result.success(vo);
    }

    //4.修改这张表
    @PutMapping("/{supplierId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PURCHASER')")
    public Result<SupplierVO> updateSupplier(@PathVariable Long supplierId, @RequestBody @Valid UpdateSupplierDTO updateSupplierDTO) {
        SupplierVO vo = supplierService.updateSupplier(supplierId,updateSupplierDTO);
        return Result.success(vo);
    }
}
