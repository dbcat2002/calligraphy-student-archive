package com.calligraphy.modules.log.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("log_operation")
public class LogOperation {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String requestId;
    private Long operatorId;
    private String operatorName;
    private String targetType;
    private Long targetId;
    private String action;
    private String beforeData;
    private String afterData;
    private String ip;
    private String userAgent;
    private Boolean success;
    private String failReason;
    private String remark;
    private LocalDateTime createdAt;
}
