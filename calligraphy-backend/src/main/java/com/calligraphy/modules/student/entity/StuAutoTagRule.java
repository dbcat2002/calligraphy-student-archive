package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.calligraphy.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stu_auto_tag_rule")
public class StuAutoTagRule extends BaseEntity {
    private String ruleCode;
    private String ruleName;
    private Long tagId;
    private String tagCategory;
    private String checkExpression;
    private String checkCron;
    private Integer isEnabled;
    private Integer priority;
    private String description;
}
