package com.calligraphy.modules.student.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class StudentTagDTO {
    @NotEmpty(message = "标签列表不能为空")
    private List<Long> tagIds;
}
