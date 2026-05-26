package com.calligraphy.modules.system.vo;

import java.util.List;
import lombok.Data;

@Data
public class PermTreeNodeVO {
    private Long id;
    private String permCode;
    private String permName;
    private String module;
    private String action;
    private String type;
    private Long parentId;
    private Integer sortOrder;
    private String description;
    private List<PermTreeNodeVO> children;
}
