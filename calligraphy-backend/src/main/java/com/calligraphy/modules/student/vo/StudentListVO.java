package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class StudentListVO {
    private Long id;
    private String studentNo;
    private String name;
    private String wechatNickname;
    private String phone;
    private String currentStage;
    private String currentTeamName;
    private String currentOwnerName;
    private String currentSupervisorName;
    private String intentLevel;
    private String dealStatus;
    private String userStatus;
    private String riskStatus;
    private String assignmentStatus;
    private List<TagBriefVO> tags;
    private LocalDateTime lastFollowupAt;
}
