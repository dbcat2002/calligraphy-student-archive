package com.calligraphy.modules.log.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class LogOperationVO {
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
