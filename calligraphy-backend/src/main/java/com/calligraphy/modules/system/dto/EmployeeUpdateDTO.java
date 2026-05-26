package com.calligraphy.modules.system.dto;

import lombok.Data;

@Data
public class EmployeeUpdateDTO {
    private String realName;
    private String phone;
    private String email;
    private Long teamId;
    private Long primaryRoleId;
    private String remark;
}
