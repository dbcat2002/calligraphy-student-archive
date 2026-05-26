package com.calligraphy.modules.org.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TeamUpdateDTO {
    @Size(max = 64)
    private String teamName;

    private String teamType;

    @Size(max = 255)
    private String description;

    private Integer sortOrder;

    private Integer status;
}
