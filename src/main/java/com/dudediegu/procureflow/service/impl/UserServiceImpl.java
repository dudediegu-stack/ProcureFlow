package com.dudediegu.procureflow.service.impl;

import com.dudediegu.procureflow.service.UserService;
import com.dudediegu.procureflow.vo.RoleVO;
import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private UserMapper userMapper;

    //根据用户的id返回其对应的职位
    @Override
    public Result<List<RoleVO>> roles(Long userId) {
        List<RoleVO> roleList = userMapper.selectByUserId(userId);

        return Result.success(roleList);

    }
}
