package com.calligraphy.modules.org.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class SupervisorHistoryVO {
    private Long id;
    private Long supervisorId;
    private String supervisorName;
    private Long memberId;
    private String memberName;
    private Long teamId;
    private String teamName;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String changeReason;
    private Long operatorId;
    private String operatorName;
    private LocalDateTime createdAt;
}
