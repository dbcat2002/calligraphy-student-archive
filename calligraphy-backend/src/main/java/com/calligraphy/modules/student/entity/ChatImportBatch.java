package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.calligraphy.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_import_batch")
public class ChatImportBatch extends BaseEntity {
    @TableField(exist = false)
    private Integer deleted;
    @TableField(exist = false)
    private Long createdBy;
    @TableField(exist = false)
    private Long updatedBy;
    @TableField(exist = false)
    private LocalDateTime updatedAt;

    private String batchNo;
    private String fileName;
    private String fileUrl;
    private Integer totalCount;
    private Integer successCount;
    private Integer failedCount;
    private Integer duplicateCount;
    private String status;
    private Long operatorId;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String errorSummary;
}
