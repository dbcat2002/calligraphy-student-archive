package com.calligraphy.modules.student.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TagVO {
    private Long id;
    private String tagName;
    private String tagColor;
    private String tagCategory;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createdAt;
}
