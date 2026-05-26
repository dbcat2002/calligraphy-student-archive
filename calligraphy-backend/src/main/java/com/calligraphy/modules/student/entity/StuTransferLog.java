package com.calligraphy.modules.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("stu_transfer_log")
public class StuTransferLog {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long transferId;
    private String fromStatus;
    private String toStatus;
    private String action;
    private Long operatorId;
    private String reason;
    private LocalDateTime createdAt;
}
