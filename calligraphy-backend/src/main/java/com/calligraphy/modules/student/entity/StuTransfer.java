package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.calligraphy.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stu_transfer")
public class StuTransfer extends BaseEntity {
    private String transferNo;
    private Long studentId;
    private Long initiatorId;
    private Long initiatorTeamId;
    private Long fromOwnerId;
    private String fromStage;
    private Long toTeamId;
    private Long toOwnerId;
    private Long toSupervisorId;
    private String transferType;
    private String transferReason;
    // V1.2 结构化阶段总结
    private String coreConcerns;
    private String userPersonality;
    private String currentStatusSummary;
    private String recommendedFollowup;
    private String bestContactPoint;
    private String stageSummary;
    private String riskAlert;
    private String nextStepAdvice;
    private Integer isDealt;
    private Long orderId;
    private String attachments;
    private String status;
    private LocalDateTime submittedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime rejectedAt;
    private LocalDateTime cancelledAt;
    private String rejectReason;
    private String cancelReason;
    private String remark;
}
