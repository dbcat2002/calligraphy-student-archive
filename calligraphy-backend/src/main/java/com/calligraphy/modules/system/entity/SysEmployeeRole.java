package com.calligraphy.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_employee_role")
public class SysEmployeeRole {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long employeeId;
    private Long roleId;
    private Integer isPrimary;
}
