package com.calligraphy.modules.order.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderUpdateDTO {
    private String productType;
    private BigDecimal amount;
    private String dealAt;
    private String status;
    private String remark;
}
