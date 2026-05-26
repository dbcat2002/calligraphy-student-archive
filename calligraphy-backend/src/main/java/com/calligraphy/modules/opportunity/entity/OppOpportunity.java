package com.calligraphy.modules.opportunity.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.calligraphy.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("opp_opportunity")
public class OppOpportunity extends BaseEntity {
    private Long studentId;
    private Long ownerId;
    private String productType;
    private String intentLevel;
    private BigDecimal expectedAmount;
    private LocalDateTime expectedDealAt;
    private String status;
    private String description;
    private String nextAction;
}
