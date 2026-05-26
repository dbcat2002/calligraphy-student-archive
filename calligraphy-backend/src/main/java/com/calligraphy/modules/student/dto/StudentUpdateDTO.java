package com.calligraphy.modules.student.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class StudentUpdateDTO {
    private String name;
    private String wechatNickname;
    private String phone;
    private String wechatId;
    private String externalCustomerId;
    private String city;
    private String ageRange;
    private String sourceChannel;
    private String gender;
    private Integer age;
    private LocalDate birthday;
    private String occupation;
    private String maritalStatus;
    private Integer isRetired;
    private String freeTimeSlots;
    private LocalDate memberDockingDate;
    private String initialOverview;
    private String currentStage;
    private Long currentTeamId;
    private Long currentOwnerId;
    private String trainingCampPeriod;
    private String userStatus;
    private String intentLevel;
    private String dealStatus;
    private String riskStatus;
    private String remark;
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
    private String paymentAbility;
    private Integer needFocusFollowup;
    private String historicalConsumption;
    private String priceSensitivity;
    private String highTicketAcceptance;
    private Integer suitableAsCase;
    private String interestedMemberBenefit;
}
