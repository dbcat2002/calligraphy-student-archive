package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ChatMessageVO {
    private Long id;
    private Long batchId;
    private Long studentId;
    private Long employeeId;
    private String employeeName;
    private String conversationId;
    private String externalMessageId;
    private String senderType;
    private String senderName;
    private LocalDateTime messageTime;
    private String messageType;
    private String textContent;
    private String rawContent;
    private String mediaUrl;
    private Integer isImportant;
    private String importantReason;
    private Long importantMarkedBy;
    private LocalDateTime importantMarkedAt;
    private String batchNo;
    private String remark;
    private LocalDateTime createdAt;
}
