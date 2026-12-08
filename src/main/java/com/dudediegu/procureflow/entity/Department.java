package com.dudediegu.procureflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
}
