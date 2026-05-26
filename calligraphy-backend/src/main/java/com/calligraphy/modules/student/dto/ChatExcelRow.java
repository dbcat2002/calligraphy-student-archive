package com.calligraphy.modules.student.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class ChatExcelRow {

    @ExcelProperty("学员手机号")
    private String studentPhone;

    @ExcelProperty("企微客户ID")
    private String externalCustomerId;

    @ExcelProperty("学员微信号")
    private String studentWechatId;

    @ExcelProperty("学员姓名")
    private String studentName;

    @ExcelProperty("学员微信昵称")
    private String studentWechatNickname;

    @ExcelProperty("员工姓名")
    private String employeeName;

    @ExcelProperty("员工账号")
    private String employeeAccount;

    @ExcelProperty("发送人类型")
    private String senderType;

    @ExcelProperty("发送人名称")
    private String senderName;

    @ExcelProperty("消息时间")
    private String messageTime;

    @ExcelProperty("消息类型")
    private String messageType;

    @ExcelProperty("消息文本内容")
    private String textContent;

    @ExcelProperty("原始消息内容")
    private String rawContent;

    @ExcelProperty("原始消息ID")
    private String externalMessageId;

    @ExcelProperty("会话ID")
    private String conversationId;

    @ExcelProperty("备注")
    private String remark;
}
