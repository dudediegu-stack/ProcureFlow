package com.dudediegu.procureflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateDepartmentDTO {

    //更新部门表里的数据我选择整体删除后修改

    //除了真正可空的parentId managerUserId
    @NotBlank //@NotNull 只挡 null，"   " 这种全空格串能通过并被当成合法部门名存进库
    private String name;

    private Long parentId;

    private Long managerUserId;

    @NotNull
    private Integer enabled;



}
