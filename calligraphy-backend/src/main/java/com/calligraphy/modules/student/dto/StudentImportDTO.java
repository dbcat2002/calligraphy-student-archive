package com.calligraphy.modules.student.dto;

import lombok.Data;

@Data
public class StudentImportDTO {
    private String defaultStage;
    private Long defaultTeamId;
    private Long defaultOwnerId;
    private Long defaultSupervisorId;
    private String defaultPeriod;
    private String defaultSourceChannel;
    private String duplicateStrategy;
}
