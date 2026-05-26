package com.calligraphy.modules.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.calligraphy.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("order_record")
public class OrderRecord extends BaseEntity {
    private String orderNo;
    private Long studentId;
    private Long ownerId;
    private String productType;
    private BigDecimal amount;
    private LocalDateTime dealAt;
    private String status;
    private String remark;
}
