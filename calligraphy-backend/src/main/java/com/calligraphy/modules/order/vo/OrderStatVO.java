package com.calligraphy.modules.order.vo;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class OrderStatVO {
    private int monthTotal;
    private BigDecimal monthAmount;
    private int count980;
    private BigDecimal amount980;
    private int count3980;
    private BigDecimal amount3980;
    private int refundCount;
    private BigDecimal refundAmount;
}
