package com.calligraphy.modules.org.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("org_supervisor_member")
public class OrgSupervisorMember {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long supervisorId;
    private Long memberId;
    private Long teamId;
    private LocalDateTime startedAt;
    private String status;
    private LocalDateTime createdAt;
}
