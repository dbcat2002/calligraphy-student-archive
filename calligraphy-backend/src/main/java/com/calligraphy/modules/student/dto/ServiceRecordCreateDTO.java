package com.calligraphy.modules.student.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ServiceRecordCreateDTO {
    @NotNull(message = "学员ID不能为空")
    private Long studentId;
    private String content;
    private String serviceType;
    private String intentLevelSnapshot;
    private String riskStatusSnapshot;
    private LocalDateTime nextFollowupAt;
}
