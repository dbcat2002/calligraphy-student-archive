package com.calligraphy.modules.student.vo;

import lombok.Data;

@Data
public class TagBriefVO {
    private Long id;
    private String tagName;
    private String tagColor;
    private String tagCategory;
    private String sourceType;
}
