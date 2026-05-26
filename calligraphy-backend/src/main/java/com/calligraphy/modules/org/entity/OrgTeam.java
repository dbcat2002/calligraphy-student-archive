package com.calligraphy.modules.org.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("org_team")
public class OrgTeam {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String teamCode;
    private String teamName;
    private String teamType;
    private String description;
    private Integer sortOrder;
    private Integer status;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    private Long updatedBy;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
