package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ImportBatchVO {
    private Long id;
    private String batchNo;
    private String fileName;
    private String importType;
    private Long defaultTeamId;
    private String defaultTeamName;
    private Long defaultOwnerId;
    private String defaultOwnerName;
    private Long defaultSupervisorId;
    private String defaultSupervisorName;
    private String defaultStage;
    private String defaultPeriod;
    private String defaultSourceChannel;
    private String duplicateStrategy;
    private Integer totalCount;
    private Integer successCount;
    private Integer failedCount;
    private Integer duplicateCount;
    private Integer unassignedCount;
    private String status;
    private Long operatorId;
    private String operatorName;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String errorSummary;
    private LocalDateTime createdAt;
}
