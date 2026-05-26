package com.calligraphy.modules.log.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("log_login")
public class LogLogin {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long employeeId;
    private String username;
    private LocalDateTime loginAt;
    private String loginIp;
    private String userAgent;
    private Boolean success;
    private String failReason;
}
