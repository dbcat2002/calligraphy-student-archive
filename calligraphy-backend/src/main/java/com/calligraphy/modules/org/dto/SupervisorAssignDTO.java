package com.calligraphy.modules.org.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SupervisorAssignDTO {
    @NotNull(message = "成员ID不能为空")
    private Long memberId;

    @NotNull(message = "主管ID不能为空")
    private Long supervisorId;

    @NotNull(message = "团队ID不能为空")
    private Long teamId;

    private String reason;
}
