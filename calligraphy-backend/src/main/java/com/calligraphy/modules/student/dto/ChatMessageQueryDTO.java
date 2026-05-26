package com.calligraphy.modules.student.dto;

import lombok.Data;

@Data
public class ChatMessageQueryDTO {
    private Long studentId;
    private Long employeeId;
    private String conversationId;
    private String keyword;
    private String onlyImportant;
    private Long batchId;
    private String timeStart;
    private String timeEnd;
    private Integer pageNum = 1;
    private Integer pageSize = 50;
}
