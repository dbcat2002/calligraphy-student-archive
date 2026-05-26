package com.calligraphy.modules.opportunity.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OpportunityCreateDTO {
    @NotNull(message = "学员ID不能为空")
    private Long studentId;
    private Long ownerId;
    private String productType;
    private String intentLevel;
    private BigDecimal expectedAmount;
    private String expectedDealAt;
    private String description;
    private String nextAction;
}
