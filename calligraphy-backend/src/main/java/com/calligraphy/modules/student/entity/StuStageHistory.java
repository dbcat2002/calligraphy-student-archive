package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("stu_stage_history")
public class StuStageHistory {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long studentId;
    private String stage;
    private Long teamId;
    private Long ownerId;
    private String period;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String sourceType;
    private Long sourceRefId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
