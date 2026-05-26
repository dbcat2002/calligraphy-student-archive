package com.calligraphy.modules.order.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderCreateDTO {
    @NotNull(message = "学员ID不能为空")
    private Long studentId;
    private Long ownerId;
    private String productType;
    private BigDecimal amount;
    private String dealAt;
    private String remark;
}
