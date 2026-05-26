package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ChatImportErrorVO {
    private Long id;
    private Long batchId;
    private Integer rowNumber;
    private String rawData;
    private String errorType;
    private String errorMessage;
    private LocalDateTime createdAt;
}
