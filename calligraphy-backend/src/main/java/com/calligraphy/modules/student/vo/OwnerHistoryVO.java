package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class OwnerHistoryVO {
    private Long id;
    private Long studentId;
    private Long ownerId;
    private String ownerName;
    private Long supervisorId;
    private String supervisorName;
    private Long teamId;
    private String teamName;
    private String stage;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String sourceType;
    private Long sourceRefId;
    private Long operatorId;
    private String operatorName;
}
