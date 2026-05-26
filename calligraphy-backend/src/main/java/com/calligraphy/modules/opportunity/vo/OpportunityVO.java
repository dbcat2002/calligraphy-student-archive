package com.calligraphy.modules.opportunity.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class OpportunityVO {
    private Long id;
    private String oppNo;
    private Long studentId;
    private String studentName;
    private Long ownerId;
    private String ownerName;
    private String productType;
    private String intentLevel;
    private BigDecimal expectedAmount;
    private LocalDateTime expectedDealAt;
    private String status;
    private String description;
    private String nextAction;
    private LocalDateTime createdAt;
}
