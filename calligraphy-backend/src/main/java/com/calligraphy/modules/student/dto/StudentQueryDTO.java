package com.calligraphy.modules.student.dto;

import lombok.Data;

@Data
public class StudentQueryDTO {
    private String keyword;
    private String currentStage;
    private Long teamId;
    private Long ownerId;
    private String intentLevel;
    private String riskStatus;
    private String dealStatus;
    private String userStatus;
    private Long tagId;
    private String assignmentStatus;
    private String trainingCampPeriod;
    private String sourceChannel;
    private String lastFollowupStart;
    private String lastFollowupEnd;
    private String createdStart;
    private String createdEnd;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
