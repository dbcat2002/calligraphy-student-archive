package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class LifecycleEventVO {
    private Long id;
    private Long studentId;
    private String eventType;
    private String eventName;
    private LocalDateTime eventTime;
    private Long refId;
    private String refType;
    private String metadata;
    private Long operatorId;
    private String operatorName;
}
