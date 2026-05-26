package com.calligraphy.modules.order.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class OrderRecordVO {
    private Long id;
    private String orderNo;
    private Long studentId;
    private String studentName;
    private Long ownerId;
    private String ownerName;
    private String productType;
    private BigDecimal amount;
    private LocalDateTime dealAt;
    private String status;
    private String remark;
    private LocalDateTime createdAt;
}
