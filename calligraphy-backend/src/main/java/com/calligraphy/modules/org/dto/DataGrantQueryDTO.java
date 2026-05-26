package com.calligraphy.modules.org.dto;

import lombok.Data;

@Data
public class DataGrantQueryDTO {
    private String granteeName;
    private String targetType;
    private String grantType;
    private String status;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
