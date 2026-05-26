package com.calligraphy.modules.system.dto;

import lombok.Data;

@Data
public class RoleUpdateDTO {
    private String roleName;
    private String description;
    private Integer sortOrder;
    private Integer status;
}
