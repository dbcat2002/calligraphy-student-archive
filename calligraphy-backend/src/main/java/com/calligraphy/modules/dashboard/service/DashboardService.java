package com.calligraphy.modules.dashboard.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.calligraphy.common.constant.BizConstants;
import com.calligraphy.modules.dashboard.dto.DashboardVO;
import com.calligraphy.modules.log.entity.LogOperation;
import com.calligraphy.modules.log.service.LogOperationService;
import com.calligraphy.modules.order.entity.OrderRecord;
import com.calligraphy.modules.order.mapper.OrderRecordMapper;
import com.calligraphy.modules.student.entity.StuStudent;
import com.calligraphy.modules.student.mapper.StuStudentMapper;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import com.calligraphy.modules.system.service.SysPermissionService;
import com.calligraphy.modules.student.entity.StuTransfer;
import com.calligraphy.modules.student.mapper.StuTransferMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final StuStudentMapper studentMapper;
    private final StuTransferMapper transferMapper;
    private final OrderRecordMapper orderMapper;
    private final LogOperationService logOperationService;
    private final SysPermissionService permissionService;
    private final SysEmployeeMapper employeeMapper;

    public DashboardVO getDashboard() {
        long empId = StpUtil.getLoginIdAsLong();
        List<String> roleCodes = permissionService.getRoleCodesByEmployeeId(empId);
        boolean isAdmin = roleCodes.contains("admin");

        DashboardVO vo = new DashboardVO();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime weekStart = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toLocalDate().atStartOfDay();

        // Active students (currently owned by me, or all for admin)
        if (isAdmin) {
            vo.setActiveStudents(studentMapper.selectCount(new LambdaQueryWrapper<>()));
        } else {
            vo.setActiveStudents(studentMapper.selectCount(
                    new LambdaQueryWrapper<StuStudent>().eq(StuStudent::getCurrentOwnerId, empId)));
        }

        // Weekly new students
        vo.setWeeklyNew(studentMapper.selectCount(
                new LambdaQueryWrapper<StuStudent>().ge(StuStudent::getCreatedAt, weekStart)));

        // Pending transfers (to me)
        vo.setPendingTransfers(transferMapper.selectCount(
                new LambdaQueryWrapper<StuTransfer>().eq(StuTransfer::getToOwnerId, empId)
                        .eq(StuTransfer::getStatus, "pending")));

        // Weekly deals
        List<OrderRecord> weeklyOrders = orderMapper.selectList(
                new LambdaQueryWrapper<OrderRecord>().eq(OrderRecord::getStatus, "paid")
                        .ge(OrderRecord::getCreatedAt, weekStart));
        vo.setWeeklyDeals((long) weeklyOrders.size());

        long count980 = weeklyOrders.stream().filter(o -> BizConstants.PRODUCT_980.equals(o.getProductType())).count();
        long count3980 = weeklyOrders.stream().filter(o -> BizConstants.PRODUCT_3980.equals(o.getProductType())).count();
        vo.setWeeklyDealDetail(String.format("%d 单 980 / %d 单 3980", count980, count3980));

        // Team distribution by stage
        List<DashboardVO.TeamDistribution> distList = new ArrayList<>();
        for (String stage : BizConstants.STAGES) {
            DashboardVO.TeamDistribution d = new DashboardVO.TeamDistribution();
            d.setStage(BizConstants.stageName(stage));
            d.setTotal(studentMapper.selectCount(
                    new LambdaQueryWrapper<StuStudent>().eq(StuStudent::getCurrentStage, stage)));
            d.setActive(studentMapper.selectCount(
                    new LambdaQueryWrapper<StuStudent>().eq(StuStudent::getCurrentStage, stage)
                            .ge(StuStudent::getLastFollowupAt, now.minusDays(7))));
            distList.add(d);
        }
        vo.setTeamDistribution(distList);

        // Transfer funnel (this month)
        LocalDateTime monthStart = now.withDayOfMonth(1).toLocalDate().atStartOfDay();
        DashboardVO.TransferFunnel funnel = new DashboardVO.TransferFunnel();
        funnel.setInitiated(transferMapper.selectCount(
                new LambdaQueryWrapper<StuTransfer>().ge(StuTransfer::getCreatedAt, monthStart)));
        funnel.setSubmitted(transferMapper.selectCount(
                new LambdaQueryWrapper<StuTransfer>().ge(StuTransfer::getCreatedAt, monthStart)
                        .ne(StuTransfer::getStatus, "draft")));
        funnel.setAccepted(transferMapper.selectCount(
                new LambdaQueryWrapper<StuTransfer>().eq(StuTransfer::getStatus, "accepted")
                        .ge(StuTransfer::getCreatedAt, monthStart)));
        funnel.setRejected(transferMapper.selectCount(
                new LambdaQueryWrapper<StuTransfer>().eq(StuTransfer::getStatus, "rejected")
                        .ge(StuTransfer::getCreatedAt, monthStart)));
        funnel.setCancelled(transferMapper.selectCount(
                new LambdaQueryWrapper<StuTransfer>().eq(StuTransfer::getStatus, "cancelled")
                        .ge(StuTransfer::getCreatedAt, monthStart)));
        if (funnel.getSubmitted() > 0) {
            funnel.setAcceptRate(Math.round(funnel.getAccepted() * 10000.0 / funnel.getSubmitted()) / 100.0);
            funnel.setRejectRate(Math.round(funnel.getRejected() * 10000.0 / funnel.getSubmitted()) / 100.0);
        } else {
            funnel.setAcceptRate(0.0);
            funnel.setRejectRate(0.0);
        }
        vo.setTransferFunnel(funnel);

        // Recent activities (latest 10 log_operation)
        List<String> roleCodesFinal = roleCodes;
        LambdaQueryWrapper<LogOperation> logWrapper = new LambdaQueryWrapper<>();
        if (!isAdmin) {
            boolean isSupervisor = roleCodesFinal.contains("training_camp_supervisor")
                    || roleCodesFinal.contains("companion_camp_supervisor")
                    || roleCodesFinal.contains("member_service_supervisor");
            if (isSupervisor) {
                SysEmployee me = employeeMapper.selectById(empId);
                if (me != null && me.getTeamId() != null) {
                    List<Long> teamEmpIds = employeeMapper.selectList(
                            new LambdaQueryWrapper<SysEmployee>().eq(SysEmployee::getTeamId, me.getTeamId())
                    ).stream().map(SysEmployee::getId).collect(Collectors.toList());
                    if (!teamEmpIds.isEmpty()) {
                        logWrapper.in(LogOperation::getOperatorId, teamEmpIds);
                    } else {
                        logWrapper.eq(LogOperation::getOperatorId, empId);
                    }
                } else {
                    logWrapper.eq(LogOperation::getOperatorId, empId);
                }
            } else {
                logWrapper.eq(LogOperation::getOperatorId, empId);
            }
        }
        logWrapper.orderByDesc(LogOperation::getCreatedAt).last("LIMIT 10");
        List<LogOperation> recentLogs = logOperationService.list(logWrapper);

        List<DashboardVO.RecentActivity> activities = recentLogs.stream().map(logOp -> {
            DashboardVO.RecentActivity act = new DashboardVO.RecentActivity();
            act.setTime(logOp.getCreatedAt() != null ? logOp.getCreatedAt().toString().replace("T", " ").substring(0, 16) : "");
            act.setTitle(buildActivityTitle(logOp));
            act.setDesc(buildActivityDesc(logOp));
            act.setType(getActivityType(logOp));
            return act;
        }).collect(Collectors.toList());
        vo.setRecentActivities(activities);

        return vo;
    }

    private String buildActivityTitle(LogOperation logOp) {
        String action = logOp.getAction();
        String name = logOp.getOperatorName() != null ? logOp.getOperatorName() : "系统";
        return switch (action) {
            case "accept" -> "流转接收 · " + name + " 接收了流转单";
            case "reject" -> "流转退回 · " + name + " 退回了流转单";
            case "submit" -> "流转提交 · " + name + " 提交了流转单";
            case "cancel" -> "流转取消 · " + name + " 取消了流转单";
            case "import_finish" -> "导入完成 · " + name;
            case "create" -> "新建 · " + name + " 创建了 " + logOp.getTargetType();
            case "update" -> "更新 · " + name + " 更新了 " + logOp.getTargetType();
            case "delete" -> "删除 · " + name + " 删除了 " + logOp.getTargetType();
            case "mark_important" -> "标重点 · " + name + " 标记了聊天消息";
            case "assign" -> "分配 · " + name + " 分配了学员";
            default -> action + " · " + name;
        };
    }

    private String buildActivityDesc(LogOperation logOp) {
        if (logOp.getRemark() != null && !logOp.getRemark().isEmpty()) {
            return logOp.getRemark();
        }
        if (logOp.getTargetType() != null && logOp.getTargetId() != null) {
            return logOp.getTargetType() + " #" + logOp.getTargetId();
        }
        return "";
    }

    private String getActivityType(LogOperation logOp) {
        String action = logOp.getAction();
        if ("accept".equals(action) || "create".equals(action)) return "success";
        if ("reject".equals(action)) return "warning";
        if ("cancel".equals(action) || "delete".equals(action)) return "muted";
        return "";
    }

    public Map<String, Integer> getBadges() {
        long empId = StpUtil.getLoginIdAsLong();
        List<String> roleCodes = permissionService.getRoleCodesByEmployeeId(empId);
        boolean isAdmin = roleCodes.contains("admin");
        boolean isSupervisor = roleCodes.stream().anyMatch(c -> c.endsWith("_supervisor"));

        Map<String, Integer> badges = new HashMap<>();

        // Pending transfers count
        long pendingCount = transferMapper.selectCount(
                new LambdaQueryWrapper<StuTransfer>().eq(StuTransfer::getToOwnerId, empId)
                        .eq(StuTransfer::getStatus, "pending"));
        badges.put("pendingTransfers", (int) pendingCount);

        // Unassigned students count (admin & supervisor only)
        if (isAdmin || isSupervisor) {
            long unassignedCount = studentMapper.selectCount(
                    new LambdaQueryWrapper<StuStudent>().isNull(StuStudent::getCurrentOwnerId)
                            .or().eq(StuStudent::getCurrentOwnerId, 0));
            badges.put("unassignedStudents", (int) unassignedCount);
        }

        return badges;
    }
}
