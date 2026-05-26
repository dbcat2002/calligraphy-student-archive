package com.calligraphy.modules.org.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DataGrantCreateDTO {
    @NotNull(message = "被授权人不能为空")
    private Long granteeEmployeeId;

    @NotNull(message = "对象类型不能为空")
    private String targetType;

    @NotNull(message = "对象ID不能为空")
    private Long targetId;

    private String grantType;

    private LocalDateTime validUntil;

    @Size(max = 255)
    private String reason;
}
