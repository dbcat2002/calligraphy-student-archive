package com.calligraphy.modules.student.vo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Data;

@Data
public class StudentDetailVO {
    private Long id;
    private String studentNo;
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
    // 归属
    private String currentStage;
    private Long currentTeamId;
    private String currentTeamName;
    private Long currentOwnerId;
    private String currentOwnerName;
    private Long currentSupervisorId;
    private String currentSupervisorName;
    private String trainingCampPeriod;
    private String assignmentStatus;
    private String userStatus;
    private LocalDate enrollmentDate;
    private String riskStatus;
    private String intentLevel;
    private String dealStatus;
    private String purchasedProducts;
    // 会员活跃和认可度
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
    // 消费能力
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
    private LocalDateTime createdAt;
    // 关联数据
    private Map<String, List<TagBriefVO>> tagsByCategory;
    private List<GiftProductVO> giftProducts;
    // 访问级别
    private String permissionLevel;
}
