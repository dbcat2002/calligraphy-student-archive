package com.calligraphy.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_permission")
public class SysPermission {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String permCode;
    private String permName;
    private String module;
    private String action;
    private String type;
    private Long parentId;
    private Integer sortOrder;
    private String description;
}
