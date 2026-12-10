package com.dudediegu.procureflow.controller;

import com.dudediegu.procureflow.common.result.Result;
import com.dudediegu.procureflow.dto.CreateDepartmentDTO;
import com.dudediegu.procureflow.dto.UpdateDepartmentDTO;
import com.dudediegu.procureflow.mapper.DepartmentMapper;
import com.dudediegu.procureflow.service.DepartmentService;
import com.dudediegu.procureflow.vo.DepartmentVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 部门维护。路径对齐契约 docs/api/ProcureFlow-API.md 的 /departments，
 * 不再寄生在 /api/users 下面。
 */
@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    @Autowired
    private DepartmentService departmentService;


    /**
     * 读：只要登录即可，故意不加 @PreAuthorize。
     * 理由：新建用户时前端要渲染「所属部门」下拉框，申请列表也要按部门筛选，
     * 普通员工读不到选项池，这两个页面就没法用。
     */
    @GetMapping
    public Result<List<DepartmentVO>> list() {

        return Result.success(departmentService.listEnabled());
    }

    /** 写：组织架构变更影响全员，只有管理员能动 */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<DepartmentVO> create(@Valid @RequestBody CreateDepartmentDTO createDepartmentDTO) {
        return Result.success(departmentService.create(createDepartmentDTO));
    }

    //修改部门表，仅管理员权限可以修改
    @PutMapping("/{departmentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<DepartmentVO> update(@PathVariable Long departmentId, @Valid @RequestBody UpdateDepartmentDTO updateDepartmentDTO) {
        DepartmentVO VO = departmentService.update(departmentId,updateDepartmentDTO);
        return Result.success(VO);
    }
}
