package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.calligraphy.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stu_student")
public class StuStudent extends BaseEntity {
    private String studentNo;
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
    // 归属与状态
    private String currentStage;
    private Long currentTeamId;
    private Long currentOwnerId;
    private Long currentSupervisorId;
    private String trainingCampPeriod;
    private String assignmentStatus;
    private String userStatus;
    private LocalDate enrollmentDate;
    private String riskStatus;
    private String intentLevel;
    private String dealStatus;
    private String purchasedProducts;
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
    // V1.2 会员消费能力初级判断
    private String paymentAbility;
    private Integer needFocusFollowup;
    private String historicalConsumption;
    private String priceSensitivity;
    private String highTicketAcceptance;
    private Integer suitableAsCase;
    private String interestedMemberBenefit;
    // 其他
    private String remark;
    private LocalDateTime lastFollowupAt;
}
