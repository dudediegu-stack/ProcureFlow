package com.dudediegu.procureflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("pf_department")
public class Department {
    /** 跟随数据库 AUTO_INCREMENT，理由同 User：雪花 ID 会超出前端数字精度 */
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long parentId;
    private Long managerUserId;
    private Integer enabled;

    //给部门表新增创建时间和修改时间
    @TableField(value = "created_at",fill = FieldFill.INSERT)
    private LocalDateTime createAt;

    @TableField(value = "updated_at",fill = FieldFill.UPDATE)
    private LocalDateTime updateAt;
}
