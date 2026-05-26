package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class TransferVO {
    private Long id;
    private String transferNo;
    private Long studentId;
    private String studentName;
    private String studentNo;
    private String studentPhone;
    private Long initiatorId;
    private String initiatorName;
    private Long initiatorTeamId;
    private String initiatorTeamName;
    private Long fromOwnerId;
    private String fromOwnerName;
    private String fromStage;
    private Long toTeamId;
    private String toTeamName;
    private Long toOwnerId;
    private String toOwnerName;
    private Long toSupervisorId;
    private String toSupervisorName;
    private String transferType;
    private String transferReason;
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
    private String status;
    private LocalDateTime submittedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime rejectedAt;
    private LocalDateTime cancelledAt;
    private String rejectReason;
    private String cancelReason;
    private String remark;
    private LocalDateTime createdAt;
    private List<TransferLogVO> logs;
}
