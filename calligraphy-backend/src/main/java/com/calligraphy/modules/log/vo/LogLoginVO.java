package com.calligraphy.modules.log.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class LogLoginVO {
    private Long id;
    private Long employeeId;
    private String username;
    private LocalDateTime loginAt;
    private String loginIp;
    private String userAgent;
    private Boolean success;
    private String failReason;
}
