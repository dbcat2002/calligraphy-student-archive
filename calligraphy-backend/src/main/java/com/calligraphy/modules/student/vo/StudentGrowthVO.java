package com.calligraphy.modules.student.vo;

import lombok.Data;

@Data
public class StudentGrowthVO {
    private Integer learningDays;
    private String currentUserStatus;
    private String currentRiskStatus;
    private String lastInteractionTime;
    private String currentAdvice;
}
