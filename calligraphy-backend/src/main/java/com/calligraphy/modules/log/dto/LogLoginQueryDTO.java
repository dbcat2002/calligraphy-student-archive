package com.calligraphy.modules.log.dto;

import lombok.Data;

@Data
public class LogLoginQueryDTO {
    private String username;
    private String loginIp;
    private Boolean success;
    private String startTime;
    private String endTime;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
