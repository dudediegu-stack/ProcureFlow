package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dudediegu.procureflow.common.exception.BusinessBadRequestException;
import com.dudediegu.procureflow.common.exception.BusinessConflictException;
import com.dudediegu.procureflow.common.exception.BusinessNotFoundException;
import com.dudediegu.procureflow.dto.CreateSupplierDTO;
import com.dudediegu.procureflow.dto.UpdateSupplierDTO;
import com.dudediegu.procureflow.entity.Supplier;
import com.dudediegu.procureflow.mapper.SupplierMapper;
import com.dudediegu.procureflow.service.SupplierService;
import com.dudediegu.procureflow.vo.PageVO;
import com.dudediegu.procureflow.vo.SupplierVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class SupplierServiceImpl implements SupplierService {
    @Autowired
    private SupplierMapper supplierMapper;

    //默认单页最大100条
    private static final int MAX_PAGE_SIZE = 100;


    @Override
    //添加供应商信息
    public SupplierVO addSupplier(CreateSupplierDTO createSupplierDTO) {
        //1.根据code查表里有没有这个信息，有的话抛409
        String code = createSupplierDTO.getCode();
        returnDuplicateKeyException(code);
        //2.没有的话insert
        Supplier supplier = new Supplier();
        BeanUtils.copyProperties(createSupplierDTO, supplier);
        int insert = supplierMapper.insert(supplier);
        if(insert == 0){
            throw new BusinessConflictException("当前信息插入失败");
        }

        //3.封装返回VO
        SupplierVO supplierVO = new SupplierVO();
        BeanUtils.copyProperties(supplier, supplierVO);
        return supplierVO;
    }

    @Override
    //分页查询
    public PageVO<SupplierVO> getAllSuppliers(String keyword,
                                              Boolean enabled,
                                              Integer page,
                                              Integer size) {
        //1.先配置页码
        int pageNum = (page == null || page < 1) ? 1 : page;
        int sizeNum = (size == null || size < 1) ? 10 : Math.min(size, MAX_PAGE_SIZE);

        Page<SupplierVO> supplierPage = new Page<>(pageNum, sizeNum);
        IPage<SupplierVO> result = supplierMapper.selectSupplierPage(supplierPage,keyword,enabled);

        return PageVO.of(result);
    }

    @Override
    //获得供应商详情
    public SupplierVO getSupplierById(Long supplierId) {
        //1.没有相应数据，抛404
        Supplier supplier = returnBusinessNotFoundException(supplierId);
        //2.有了直接拷过去
        SupplierVO supplierVO = new SupplierVO();
        BeanUtils.copyProperties(supplier, supplierVO);
        return supplierVO;
    }

    @Override
    //修改供应商表
    public SupplierVO updateSupplier(Long supplierId, UpdateSupplierDTO updateSupplierDTO) {
        //1.先查一下，有没有该供应商信息 404
        returnBusinessNotFoundException(supplierId);

        //2.判断本次有没有修改的东西，如果没有的话抛400 防止污染表的updatedAt
        //注我们的策略是没传东西就是不改，想要清空就传空串“”
        boolean hasName = updateSupplierDTO.getName() != null;
        boolean hasContactName = updateSupplierDTO.getContactName() != null;
        boolean hasPhone = updateSupplierDTO.getPhone() != null;
        boolean hasAddress = updateSupplierDTO.getAddress() != null;
        boolean hasEnabled = updateSupplierDTO.getEnabled() != null;

        if (!hasName && !hasContactName && !hasPhone && !hasAddress && !hasEnabled) {
            //如果全部都为null的话，返回400
            throw new BusinessBadRequestException("您本次无更新任何有效信息");
        }

        //3.组装更新的对象，更新。并做一些兜底措施
        Supplier supplier = new Supplier();
        if(hasName){
            supplier.setName(updateSupplierDTO.getName());
        }

        if(hasContactName){
            supplier.setContactName(updateSupplierDTO.getContactName());
        }

        if(hasPhone){
            supplier.setPhone(updateSupplierDTO.getPhone());
        }

        if(hasAddress){
            supplier.setAddress(updateSupplierDTO.getAddress());
        }

        if(hasEnabled){
            supplier.setEnabled(updateSupplierDTO.getEnabled());
        }

        //更新
        supplier.setId(supplierId);
        int update = supplierMapper.updateById(supplier);
        //防御性操作
        if(update == 0){
            throw new BusinessNotFoundException("错做错误，请重试");
        }

        //4.组装返回VO

        SupplierVO supplierVO = new SupplierVO();
        Supplier newSupplier = supplierMapper.selectById(supplierId);
        BeanUtils.copyProperties(newSupplier, supplierVO);
        return supplierVO;

    }

    //表中已经有信息了，返回409
    private void returnDuplicateKeyException(String code){
        int num = supplierMapper.countByCode(code);
        if(num > 0){
            throw new BusinessConflictException("该供应商信息已存在");
        }
    }

    //如果表中没有对应数据，抛404
    private Supplier returnBusinessNotFoundException(Long supplierId){
        Supplier supplier = supplierMapper.selectById(supplierId);
        if(supplier == null || supplier.getId() == null){
            throw new BusinessNotFoundException("没有该供应商详情");
        }
        return supplier;
    }
}
