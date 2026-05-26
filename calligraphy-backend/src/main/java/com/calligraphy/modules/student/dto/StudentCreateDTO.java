package com.calligraphy.modules.student.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;

@Data
public class StudentCreateDTO {
    @NotBlank(message = "姓名不能为空")
    private String name;
    private String wechatNickname;
    private String phone;
    private String wechatId;
    private String externalCustomerId;
    private String city;
    private String ageRange;
    private String sourceChannel;
    // V1.2 基础信息扩展
    private String gender;
    private Integer age;
    private LocalDate birthday;
    private String occupation;
    private String maritalStatus;
    private Integer isRetired;
    private String freeTimeSlots;
    private LocalDate memberDockingDate;
    private String initialOverview;
    // 归属
    @NotBlank(message = "当前阶段不能为空")
    private String currentStage;
    private Long currentTeamId;
    private Long currentOwnerId;
    private String trainingCampPeriod;
    // 业务标记
    private String userStatus;
    private String intentLevel;
    private String dealStatus;
    private String riskStatus;
    private String remark;
    // V1.2 会员活跃和认可度
    private String activityLevel;
    private String serviceParticipation;
    private String classIntegration;
    private String currentSatisfaction;
    private String bestPoint;
    private String worstPoint;
    private String teacherTrust;
    private String classTeacherTrust;
    private String communityBelonging;
    private String willingToShare;
    private String spreadWillingness;
    private String emotionalValueNeed;
    private String companionshipNeed;
    // V1.2 消费能力
    private String paymentAbility;
    private Integer needFocusFollowup;
    private String historicalConsumption;
    private String priceSensitivity;
    private String highTicketAcceptance;
    private Integer suitableAsCase;
    private String interestedMemberBenefit;
}
