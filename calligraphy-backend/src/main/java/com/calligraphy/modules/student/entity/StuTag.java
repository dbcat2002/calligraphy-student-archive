package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.calligraphy.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stu_tag")
public class StuTag extends BaseEntity {
    private String tagName;
    private String tagColor;
    private String tagCategory;
    private Integer sortOrder;
    private Integer status;
}
