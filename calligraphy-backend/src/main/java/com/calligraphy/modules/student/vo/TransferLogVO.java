package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TransferLogVO {
    private Long id;
    private Long transferId;
    private String fromStatus;
    private String toStatus;
    private String action;
    private Long operatorId;
    private String operatorName;
    private String reason;
    private LocalDateTime createdAt;
}
