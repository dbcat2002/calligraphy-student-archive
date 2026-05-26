package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("chat_import_error")
public class ChatImportError {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long batchId;
    private Integer rowNumber;
    private String rawData;
    private String errorType;
    private String errorMessage;
    private LocalDateTime createdAt;
}
