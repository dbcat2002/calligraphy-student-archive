package com.calligraphy.modules.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TeamCreateDTO {
    @NotBlank(message = "团队编码不能为空")
    @Size(max = 64)
    private String teamCode;

    @NotBlank(message = "团队名称不能为空")
    @Size(max = 64)
    private String teamName;

    @NotBlank(message = "团队类型不能为空")
    private String teamType;

    @Size(max = 255)
    private String description;

    private Integer sortOrder;
}
