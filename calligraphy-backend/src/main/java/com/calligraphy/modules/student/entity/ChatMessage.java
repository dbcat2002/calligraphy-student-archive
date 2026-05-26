package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("chat_message")
public class ChatMessage {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long batchId;
    private Long studentId;
    private Long employeeId;
    private String conversationId;
    private String externalMessageId;
    private String senderType;
    private String senderName;
    private LocalDateTime messageTime;
    private String messageType;
    private String textContent;
    private String rawContent;
    private String mediaUrl;
    private String contentHash;
    private Integer isImportant;
    private String importantReason;
    private Long importantMarkedBy;
    private LocalDateTime importantMarkedAt;
    private String remark;
    private LocalDateTime createdAt;
}
