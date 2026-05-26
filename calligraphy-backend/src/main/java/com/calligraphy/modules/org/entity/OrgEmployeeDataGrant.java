package com.calligraphy.modules.org.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("org_employee_data_grant")
public class OrgEmployeeDataGrant {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long granteeEmployeeId;
    private String targetType;
    private Long targetId;
    private String grantType;
    private LocalDateTime validUntil;
    private Long grantedBy;
    private String reason;
    private String status;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    private Long updatedBy;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
