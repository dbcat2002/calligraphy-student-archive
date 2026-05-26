package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.calligraphy.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stu_service_record")
public class StuServiceRecord extends BaseEntity {
    private Long studentId;
    private Long ownerId;
    private String stage;
    private String content;
    private String serviceType;
    private String intentLevelSnapshot;
    private String riskStatusSnapshot;
    private LocalDateTime nextFollowupAt;
    private String attachments;
}
