package com.calligraphy.modules.system.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class RoleVO {
    private Long id;
    private String roleCode;
    private String roleName;
    private String description;
    private Integer isBuiltin;
    private Integer sortOrder;
    private Integer status;
    private Integer permCount;
    private Integer userCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
