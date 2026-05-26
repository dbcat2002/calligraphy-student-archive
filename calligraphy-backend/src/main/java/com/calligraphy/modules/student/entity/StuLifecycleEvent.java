package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("stu_lifecycle_event")
public class StuLifecycleEvent {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long studentId;
    private String eventType;
    private String eventName;
    private LocalDateTime eventTime;
    private Long refId;
    private String refType;
    private String metadata;
    private Long operatorId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
