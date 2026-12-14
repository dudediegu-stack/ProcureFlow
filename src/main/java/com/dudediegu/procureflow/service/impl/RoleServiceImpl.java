package com.dudediegu.procureflow.service.impl;

import com.dudediegu.procureflow.common.exception.BusinessBadRequestException;
import com.dudediegu.procureflow.mapper.RoleMapper;
import com.dudediegu.procureflow.service.RoleService;
import com.dudediegu.procureflow.vo.RoleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoleServiceImpl implements RoleService {

    @Autowired
    private RoleMapper roleMapper;

    //管理员权限返回所有用户信息
    @Override
    public List<RoleVO> roles() {
        List<RoleVO> roleVOS = roleMapper.selectAll();
        //防御性编程，返回之前都要判断一下是否为空
        if (roleVOS == null) {
            throw  new BusinessBadRequestException("当前请求出错，请重试");
        }
        return roleVOS;
    }
}
