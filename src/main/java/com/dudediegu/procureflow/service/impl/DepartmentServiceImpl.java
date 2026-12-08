package com.dudediegu.procureflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dudediegu.procureflow.common.exception.BusinessBadRequestException;
import com.dudediegu.procureflow.common.exception.BusinessConflictException;
import com.dudediegu.procureflow.common.exception.BusinessNotFoundException;
import com.dudediegu.procureflow.dto.CreateDepartmentDTO;
import com.dudediegu.procureflow.entity.Department;
import com.dudediegu.procureflow.entity.User;
import com.dudediegu.procureflow.mapper.DepartmentMapper;
import com.dudediegu.procureflow.mapper.UserMapper;
import com.dudediegu.procureflow.service.DepartmentService;
import com.dudediegu.procureflow.vo.DepartmentVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DepartmentServiceImpl implements DepartmentService {

    @Autowired
    private DepartmentMapper departmentMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public List<DepartmentVO> listEnabled() {
        //只给启用中的部门：停用的部门仍要留库（历史单据还挂在它身上），但不能出现在下拉框里
        return departmentMapper.selectList(
                        new LambdaQueryWrapper<Department>()
                                .select(Department::getId, Department::getName)
                                .eq(Department::getEnabled, 1)
                )
                .stream()
                .map(department -> {
                    DepartmentVO vo = new DepartmentVO();
                    vo.setId(department.getId());
                    vo.setName(department.getName());
                    return vo;
                })
                .collect(Collectors.toList());
    }

    @Override
    public DepartmentVO create(CreateDepartmentDTO createDepartmentDTO) {
        String name = createDepartmentDTO.getName();

        //1.名称重复先给一句人话提示。注意这不是正确性保障：
        //  并发下两个请求可能同时通过这里，最后仍靠唯一索引 uk_department_name 兜住，
        //  那时 DuplicateKeyException 会命中 GlobalExceptionHandler 同样返 409。
        if (departmentMapper.countByName(name) > 0) {
            throw new BusinessConflictException("部门名称已存在：" + name);
        }

        //2.父部门：允许 null（根部门）；有值时必须「它自己存在」。

        Long parentId = createDepartmentDTO.getParentId();
        if (parentId != null && departmentMapper.selectById(parentId) == null) {
            throw new BusinessNotFoundException("父级部门不存在：" + parentId);
        }

        //3.部门经理：允许 null（可后补）；有值必须是真实存在且在职的人。
        //  注意：这里只是登记「组织事实」，鉴权仍然只认 pf_user_role，

        Long managerUserId = createDepartmentDTO.getManagerUserId();
        if (managerUserId != null) {
            User manager = userMapper.selectById(managerUserId);
            if (manager == null) {
                throw new BusinessNotFoundException("部门经理不存在：" + managerUserId);
            }
            if (Integer.valueOf(0).equals(manager.getStatus())) {
                throw new BusinessBadRequestException("该用户已离职，不能设为部门经理：" + managerUserId);
            }
        }

        //4.落库（enabled 默认 1，新建即启用）
        Department department = new Department();
        department.setName(name);
        department.setParentId(parentId);
        department.setManagerUserId(managerUserId);
        department.setEnabled(1);
        departmentMapper.insert(department);

        //5.出口只给 id + name，实体不外泄
        DepartmentVO vo = new DepartmentVO();
        vo.setId(department.getId());
        vo.setName(department.getName());
        return vo;
    }
}
