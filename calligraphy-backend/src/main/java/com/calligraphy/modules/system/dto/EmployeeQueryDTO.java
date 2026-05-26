package com.calligraphy.modules.system.dto;

import lombok.Data;

@Data
public class EmployeeQueryDTO {
    private String keyword;
    private Long teamId;
    private Long primaryRoleId;
    private Integer status;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
