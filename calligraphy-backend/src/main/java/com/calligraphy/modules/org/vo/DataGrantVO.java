package com.calligraphy.modules.org.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class DataGrantVO {
    private Long id;
    private Long granteeEmployeeId;
    private String granteeEmployeeName;
    private String targetType;
    private Long targetId;
    private String targetName;
    private String grantType;
    private LocalDateTime validUntil;
    private Long grantedBy;
    private String grantedByName;
    private String reason;
    private String status;
    private LocalDateTime createdAt;
}
