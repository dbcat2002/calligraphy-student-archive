package com.calligraphy.modules.org.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class SupervisorRelationVO {
    private Long id;
    private Long supervisorId;
    private String supervisorName;
    private Long memberId;
    private String memberName;
    private Long teamId;
    private String teamName;
    private LocalDateTime startedAt;
    private String status;
}
