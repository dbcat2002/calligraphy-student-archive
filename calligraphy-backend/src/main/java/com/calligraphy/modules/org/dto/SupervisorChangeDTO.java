package com.calligraphy.modules.org.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SupervisorChangeDTO {
    @NotNull(message = "成员ID不能为空")
    private Long memberId;

    @NotNull(message = "新主管ID不能为空")
    private Long newSupervisorId;

    @NotNull(message = "变更原因不能为空")
    private String reason;
}
