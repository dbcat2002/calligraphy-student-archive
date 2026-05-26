package com.calligraphy.modules.student.dto;

import lombok.Data;

import java.util.List;

@Data
public class BatchAssignDTO {
    private List<Long> studentIds;
    private Long ownerId;
    private String distributionMode;
}
