package com.dudediegu.procureflow.vo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 部门简要信息，登录响应里的 user.department */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("pf_department")  //标签关联数据库的表
public class DepartmentVO {
    private Long id;
    private String name;
}
