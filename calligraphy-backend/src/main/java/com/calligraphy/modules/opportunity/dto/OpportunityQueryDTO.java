package com.calligraphy.modules.opportunity.dto;

import lombok.Data;

@Data
public class OpportunityQueryDTO {
    private Long studentId;
    private String studentName;
    private String productType;
    private String intentLevel;
    private String status;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
