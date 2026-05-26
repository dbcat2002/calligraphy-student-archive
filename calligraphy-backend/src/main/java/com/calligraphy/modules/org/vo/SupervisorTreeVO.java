package com.calligraphy.modules.org.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class SupervisorTreeVO {
    private Long teamId;
    private String teamName;
    private String teamType;
    private List<SupervisorNode> supervisors;

    @Data
    public static class SupervisorNode {
        private Long supervisorId;
        private String supervisorName;
        private String supervisorCode;
        private List<MemberNode> members;
    }

    @Data
    public static class MemberNode {
        private Long memberId;
        private String memberName;
        private String memberCode;
        private Integer studentCount;
        private LocalDateTime startedAt;
    }
}
