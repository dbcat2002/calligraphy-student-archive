package com.calligraphy.modules.student.vo;

import java.time.LocalDate;
import lombok.Data;

@Data
public class GiftProductVO {
    private Long id;
    private String productName;
    private LocalDate giftDate;
    private LocalDate validUntil;
    private String status;
    private String grantedByName;
    private String remark;
}
