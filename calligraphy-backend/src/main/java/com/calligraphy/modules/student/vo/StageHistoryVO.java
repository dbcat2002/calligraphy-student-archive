package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class StageHistoryVO {
    private Long id;
    private Long studentId;
    private String stage;
    private Long teamId;
    private String teamName;
    private Long ownerId;
    private String ownerName;
    private String period;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String sourceType;
}
