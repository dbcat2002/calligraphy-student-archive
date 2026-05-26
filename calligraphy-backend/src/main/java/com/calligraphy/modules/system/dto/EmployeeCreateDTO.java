package com.calligraphy.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EmployeeCreateDTO {
    @NotBlank(message = "账号不能为空")
    private String username;

    @NotBlank(message = "姓名不能为空")
    private String realName;

    private String phone;
    private String email;
    private String remark;

    @NotNull(message = "所属团队不能为空")
    private Long teamId;

    @NotNull(message = "主角色不能为空")
    private Long primaryRoleId;
}
