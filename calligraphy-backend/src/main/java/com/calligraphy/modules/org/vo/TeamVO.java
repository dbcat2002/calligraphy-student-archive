package com.calligraphy.modules.org.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TeamVO {
    private Long id;
    private String teamCode;
    private String teamName;
    private String teamType;
    private String description;
    private Integer sortOrder;
    private Integer status;
    private String supervisorName;
    private Integer teacherCount;
    private Integer studentCount;
    private Integer monthNewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
