package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.calligraphy.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stu_gift_product")
public class StuGiftProduct extends BaseEntity {
    private Long studentId;
    private String productName;
    private LocalDate giftDate;
    private LocalDate validUntil;
    private String status;
    private Long grantedBy;
    private String remark;
}
