package com.calligraphy.modules.log.dto;

import lombok.Data;

@Data
public class LogOperationQueryDTO {
    private Long operatorId;
    private String operatorName;
    private String targetType;
    private Long targetId;
    private String action;
    private String startTime;
    private String endTime;
    private String keyword;
    private Boolean success;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
