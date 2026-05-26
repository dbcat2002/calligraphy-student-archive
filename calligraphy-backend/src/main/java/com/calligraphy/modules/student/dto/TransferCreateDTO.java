package com.calligraphy.modules.student.dto;

import lombok.Data;

import java.util.List;

@Data
public class TransferCreateDTO {
    private Long studentId;
    private String transferType;
    private Long toTeamId;
    private Long toOwnerId;
    private String transferReason;
    // V1.2 结构化
    private List<String> coreConcerns;
    private List<String> userPersonality;
    private List<String> currentStatusSummary;
    private String recommendedFollowup;
    private String bestContactPoint;
    private String stageSummary;
    private String riskAlert;
    private String nextStepAdvice;
    private Integer isDealt;
    private Long orderId;
    private String remark;
}
