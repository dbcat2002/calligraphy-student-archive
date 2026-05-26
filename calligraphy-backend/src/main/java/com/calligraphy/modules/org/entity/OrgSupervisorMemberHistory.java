package com.calligraphy.modules.org.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("org_supervisor_member_history")
public class OrgSupervisorMemberHistory {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long supervisorId;
    private Long memberId;
    private Long teamId;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String changeReason;
    private Long operatorId;
    private LocalDateTime createdAt;
}
