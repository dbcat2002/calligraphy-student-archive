package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ServiceRecordVO {
    private Long id;
    private Long studentId;
    private Long ownerId;
    private String ownerName;
    private String stage;
    private String content;
    private String serviceType;
    private String intentLevelSnapshot;
    private String riskStatusSnapshot;
    private LocalDateTime nextFollowupAt;
    private LocalDateTime createdAt;
}
