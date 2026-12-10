package com.dudediegu.procureflow.service;


import com.dudediegu.procureflow.dto.CreateDepartmentDTO;
import com.dudediegu.procureflow.dto.UpdateDepartmentDTO;
import com.dudediegu.procureflow.vo.DepartmentVO;

import java.util.List;

/**
 * 部门维护。从 UserService 里搬出来：部门是独立聚合根，
 * 挂用户服务下会让后面 PUT /departments/{id} 变成 "/api/users/departments/..." 这种荒谬路径。
 */
public interface DepartmentService {

    /** 当前启用中的部门列表，供前端下拉框与筛选器使用（普通登录用户即可读） */
    List<DepartmentVO> listEnabled();

    /** 新建部门，仅管理员 */
    DepartmentVO create(CreateDepartmentDTO createDepartmentDTO);

    //修改部门，仅管理员权限的可以修改
    DepartmentVO update(Long departmentId, UpdateDepartmentDTO updateDepartmentDTO);
}
