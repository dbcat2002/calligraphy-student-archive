package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("stu_owner_history")
public class StuOwnerHistory {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long studentId;
    private Long ownerId;
    private Long supervisorId;
    private Long teamId;
    private String stage;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String sourceType;
    private Long sourceRefId;
    private Long operatorId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
