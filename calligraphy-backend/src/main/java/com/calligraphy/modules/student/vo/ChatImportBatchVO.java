package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ChatImportBatchVO {
    private Long id;
    private String batchNo;
    private String fileName;
    private Integer totalCount;
    private Integer successCount;
    private Integer failedCount;
    private Integer duplicateCount;
    private String status;
    private Long operatorId;
    private String operatorName;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String errorSummary;
    private LocalDateTime createdAt;
}
