package com.calligraphy.modules.student.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class StudentExcelRow {
    @ExcelProperty("学员姓名")
    private String name;

    @ExcelProperty("微信昵称")
    private String wechatNickname;

    @ExcelProperty("手机号")
    private String phone;

    @ExcelProperty("微信号")
    private String wechatId;

    @ExcelProperty("企微客户ID")
    private String externalCustomerId;

    @ExcelProperty("城市")
    private String city;

    @ExcelProperty("年龄段")
    private String ageRange;

    @ExcelProperty("来源渠道")
    private String sourceChannel;

    @ExcelProperty("训练营期数")
    private String trainingCampPeriod;

    @ExcelProperty("负责人账号")
    private String ownerAccount;

    @ExcelProperty("标签")
    private String tags;

    @ExcelProperty("备注")
    private String remark;

    // V1.2 扩展列
    @ExcelProperty("性别")
    private String gender;

    @ExcelProperty("年龄")
    private Integer age;

    @ExcelProperty("生日")
    private String birthday;

    @ExcelProperty("职业/身份")
    private String occupation;

    @ExcelProperty("婚姻家庭情况")
    private String maritalStatus;

    @ExcelProperty("是否退休")
    private String isRetired;

    @ExcelProperty("空闲时间段")
    private String freeTimeSlots;

    @ExcelProperty("会员对接日期")
    private String memberDockingDate;

    @ExcelProperty("初步情况概述")
    private String initialOverview;

    @ExcelProperty("用户状态")
    private String userStatus;

    @ExcelProperty("活跃度")
    private String activityLevel;

    @ExcelProperty("服务参与度")
    private String serviceParticipation;

    @ExcelProperty("班级融入度")
    private String classIntegration;

    @ExcelProperty("当前满意度")
    private String currentSatisfaction;

    @ExcelProperty("支付能力初判")
    private String paymentAbility;

    @ExcelProperty("价格敏感度")
    private String priceSensitivity;

    @ExcelProperty("对会员权益最感兴趣点")
    private String interestedMemberBenefit;
}
