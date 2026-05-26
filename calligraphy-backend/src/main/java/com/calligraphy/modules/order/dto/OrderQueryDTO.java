package com.calligraphy.modules.order.dto;

import lombok.Data;

@Data
public class OrderQueryDTO {
    private String orderNo;
    private Long studentId;
    private String studentName;
    private String productType;
    private String status;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
