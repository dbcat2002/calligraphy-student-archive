package com.calligraphy.modules.opportunity.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OpportunityUpdateDTO {
    private String productType;
    private String intentLevel;
    private BigDecimal expectedAmount;
    private String expectedDealAt;
    private String status;
    private String description;
    private String nextAction;
}
