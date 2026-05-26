package com.calligraphy.modules.system.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class EmployeeVO {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String email;
    private Integer status;
    private Long teamId;
    private String teamName;
    private Long primaryRoleId;
    private String primaryRoleName;
    private String currentSupervisorName;
    private Integer currentStudentCount;
    private Integer historyStudentCount;
    private LocalDateTime lastLoginAt;
    private String lastLoginIp;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
