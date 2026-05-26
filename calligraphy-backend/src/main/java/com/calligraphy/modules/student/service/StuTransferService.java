package com.calligraphy.modules.student.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.constant.BizConstants;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.org.entity.OrgSupervisorMember;
import com.calligraphy.modules.org.entity.OrgTeam;
import com.calligraphy.modules.org.mapper.OrgSupervisorMemberMapper;
import com.calligraphy.modules.org.mapper.OrgTeamMapper;
import com.calligraphy.modules.student.dto.TransferCreateDTO;
import com.calligraphy.modules.student.entity.*;
import com.calligraphy.modules.student.mapper.*;
import com.calligraphy.modules.student.vo.TransferLogVO;
import com.calligraphy.modules.student.vo.TransferVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import com.calligraphy.security.StudentPermissionChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StuTransferService extends ServiceImpl<StuTransferMapper, StuTransfer> {

    private final StuTransferLogMapper transferLogMapper;
    private final StuStudentMapper studentMapper;
    private final StuOwnerHistoryMapper ownerHistoryMapper;
    private final StuStageHistoryMapper stageHistoryMapper;
    private final StuLifecycleEventMapper lifecycleEventMapper;
    private final SysEmployeeMapper employeeMapper;
    private final OrgSupervisorMemberMapper supervisorMemberMapper;
    private final OrgTeamMapper teamMapper;
    private final StudentPermissionChecker permissionChecker;
    private final ObjectMapper objectMapper;

    // ---- Create Draft ----

    @Transactional(rollbackFor = Exception.class)
    public Long createDraft(TransferCreateDTO dto) {
        Long userId = StpUtil.getLoginIdAsLong();
        StuStudent student = studentMapper.selectById(dto.getStudentId());
        if (student == null || student.getDeleted() == 1) {
            throw BusinessException.param("学员不存在");
        }
        permissionChecker.assertCanEdit(userId, student.getId());

        StuTransfer transfer = new StuTransfer();
        transfer.setTransferNo(generateTransferNo());
        transfer.setStudentId(dto.getStudentId());
        transfer.setInitiatorId(userId);
        transfer.setInitiatorTeamId(student.getCurrentTeamId());
        transfer.setFromOwnerId(student.getCurrentOwnerId());
        transfer.setFromStage(student.getCurrentStage());
        transfer.setToTeamId(dto.getToTeamId());
        transfer.setToOwnerId(dto.getToOwnerId());
        if (dto.getToOwnerId() != null) {
            transfer.setToSupervisorId(findSupervisorId(dto.getToOwnerId()));
        }
        transfer.setTransferType(dto.getTransferType());
        transfer.setTransferReason(dto.getTransferReason());
        transfer.setCoreConcerns(toJson(dto.getCoreConcerns()));
        transfer.setUserPersonality(toJson(dto.getUserPersonality()));
        transfer.setCurrentStatusSummary(toJson(dto.getCurrentStatusSummary()));
        transfer.setRecommendedFollowup(dto.getRecommendedFollowup());
        transfer.setBestContactPoint(dto.getBestContactPoint());
        transfer.setStageSummary(dto.getStageSummary());
        transfer.setRiskAlert(dto.getRiskAlert());
        transfer.setNextStepAdvice(dto.getNextStepAdvice());
        transfer.setIsDealt(dto.getIsDealt() != null ? dto.getIsDealt() : 0);
        transfer.setOrderId(dto.getOrderId());
        transfer.setRemark(dto.getRemark());
        transfer.setStatus("draft");

        save(transfer);

        writeLog(transfer.getId(), null, "draft", "create", userId, null);

        return transfer.getId();
    }

    // ---- Update Draft ----

    @Transactional(rollbackFor = Exception.class)
    public void updateDraft(Long id, TransferCreateDTO dto) {
        StuTransfer transfer = getById(id);
        if (transfer == null || transfer.getDeleted() == 1) {
            throw BusinessException.param("流转单不存在");
        }
        if (!"draft".equals(transfer.getStatus())) {
            throw BusinessException.param("仅草稿可编辑");
        }

        StuTransfer update = new StuTransfer();
        update.setId(id);
        if (dto.getToTeamId() != null) update.setToTeamId(dto.getToTeamId());
        if (dto.getToOwnerId() != null) {
            update.setToOwnerId(dto.getToOwnerId());
            update.setToSupervisorId(findSupervisorId(dto.getToOwnerId()));
        }
        if (dto.getTransferType() != null) update.setTransferType(dto.getTransferType());
        if (dto.getTransferReason() != null) update.setTransferReason(dto.getTransferReason());
        if (dto.getCoreConcerns() != null) update.setCoreConcerns(toJson(dto.getCoreConcerns()));
        if (dto.getUserPersonality() != null) update.setUserPersonality(toJson(dto.getUserPersonality()));
        if (dto.getCurrentStatusSummary() != null) update.setCurrentStatusSummary(toJson(dto.getCurrentStatusSummary()));
        if (dto.getRecommendedFollowup() != null) update.setRecommendedFollowup(dto.getRecommendedFollowup());
        if (dto.getBestContactPoint() != null) update.setBestContactPoint(dto.getBestContactPoint());
        if (dto.getStageSummary() != null) update.setStageSummary(dto.getStageSummary());
        if (dto.getRiskAlert() != null) update.setRiskAlert(dto.getRiskAlert());
        if (dto.getNextStepAdvice() != null) update.setNextStepAdvice(dto.getNextStepAdvice());
        if (dto.getIsDealt() != null) update.setIsDealt(dto.getIsDealt());
        if (dto.getOrderId() != null) update.setOrderId(dto.getOrderId());
        if (dto.getRemark() != null) update.setRemark(dto.getRemark());

        updateById(update);
    }

    // ---- Submit Draft → Pending ----

    @Transactional(rollbackFor = Exception.class)
    public void submit(Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        StuTransfer transfer = getById(id);
        if (transfer == null || transfer.getDeleted() == 1) {
            throw BusinessException.param("流转单不存在");
        }
        if (!"draft".equals(transfer.getStatus())) {
            throw BusinessException.param("仅草稿可提交");
        }
        if (transfer.getInitiatorId() != null && !transfer.getInitiatorId().equals(userId)) {
            throw BusinessException.perm("仅发起人可提交");
        }

        StuTransfer update = new StuTransfer();
        update.setId(id);
        update.setStatus("pending");
        update.setSubmittedAt(LocalDateTime.now());
        updateById(update);

        writeLog(id, "draft", "pending", "submit", userId, null);

        // Lifecycle event
        writeLifecycleEvent(transfer.getStudentId(), "transfer_submit", "流转发起", userId);
    }

    // ---- Accept Transfer (Core Transaction 6.5.2) ----

    @Transactional(rollbackFor = Exception.class)
    public void accept(Long id) {
        Long receiverId = StpUtil.getLoginIdAsLong();
        StuTransfer transfer = getById(id);
        if (transfer == null || transfer.getDeleted() == 1) {
            throw BusinessException.param("流转单不存在");
        }
        if (!"pending".equals(transfer.getStatus())) {
            throw BusinessException.param("流转单状态非待接收");
        }

        // Verify receiver is the target
        boolean isTargetOwner = transfer.getToOwnerId() != null && transfer.getToOwnerId().equals(receiverId);
        boolean isTargetSupervisor = transfer.getToSupervisorId() != null && transfer.getToSupervisorId().equals(receiverId);
        boolean isAdmin = StpUtil.getRoleList().contains("admin");

        if (!isTargetOwner && !isTargetSupervisor && !isAdmin) {
            throw BusinessException.perm("您不是该流转单的接收人");
        }

        // Determine actual receiver
        Long actualOwnerId = receiverId;
        Long actualSupervisorId = findSupervisorId(receiverId);

        // 1. Update transfer
        StuTransfer updateTransfer = new StuTransfer();
        updateTransfer.setId(id);
        updateTransfer.setStatus("accepted");
        updateTransfer.setAcceptedAt(LocalDateTime.now());
        // If flowing to supervisor, the actual owner becomes the supervisor
        if (transfer.getToOwnerId() == null && isTargetSupervisor) {
            // Supervisor receives - student is temporarily under supervisor
            actualSupervisorId = findSupervisorId(receiverId);
        }
        updateById(updateTransfer);

        writeLog(id, "pending", "accepted", "accept", receiverId, null);

        // 2. Close old owner_history
        List<StuOwnerHistory> activeHistories = ownerHistoryMapper.selectList(
                new LambdaQueryWrapper<StuOwnerHistory>()
                        .eq(StuOwnerHistory::getStudentId, transfer.getStudentId())
                        .isNull(StuOwnerHistory::getEndedAt)
                        .orderByDesc(StuOwnerHistory::getStartedAt));
        for (StuOwnerHistory oh : activeHistories) {
            oh.setEndedAt(LocalDateTime.now());
            ownerHistoryMapper.updateById(oh);
        }

        // 3. New owner_history
        String resolveStage = resolveStage(transfer);
        StuOwnerHistory newOH = new StuOwnerHistory();
        newOH.setStudentId(transfer.getStudentId());
        newOH.setOwnerId(actualOwnerId);
        newOH.setSupervisorId(actualSupervisorId);
        newOH.setTeamId(transfer.getToTeamId());
        newOH.setStage(resolveStage);
        newOH.setStartedAt(LocalDateTime.now());
        newOH.setSourceType("transfer");
        newOH.setSourceRefId(id);
        newOH.setOperatorId(receiverId);
        ownerHistoryMapper.insert(newOH);

        // 4. Cross-stage: sync stage_history
        if (!resolveStage.equals(transfer.getFromStage())) {
            List<StuStageHistory> activeStageHistories = stageHistoryMapper.selectList(
                    new LambdaQueryWrapper<StuStageHistory>()
                            .eq(StuStageHistory::getStudentId, transfer.getStudentId())
                            .isNull(StuStageHistory::getEndedAt));
            for (StuStageHistory sh : activeStageHistories) {
                sh.setEndedAt(LocalDateTime.now());
                stageHistoryMapper.updateById(sh);
            }

            StuStageHistory newSH = new StuStageHistory();
            newSH.setStudentId(transfer.getStudentId());
            newSH.setStage(resolveStage);
            newSH.setTeamId(transfer.getToTeamId());
            newSH.setOwnerId(actualOwnerId);
            newSH.setPeriod(null);
            newSH.setStartedAt(LocalDateTime.now());
            newSH.setSourceType("transfer");
            newSH.setSourceRefId(id);
            stageHistoryMapper.insert(newSH);
        }

        // 5. Update student main table
        StuStudent studentUpdate = new StuStudent();
        studentUpdate.setId(transfer.getStudentId());
        studentUpdate.setCurrentTeamId(transfer.getToTeamId());
        studentUpdate.setCurrentOwnerId(actualOwnerId);
        studentUpdate.setCurrentSupervisorId(actualSupervisorId);
        studentUpdate.setCurrentStage(resolveStage);
        studentUpdate.setAssignmentStatus("assigned");
        if (transfer.getIsDealt() != null && transfer.getIsDealt() == 1) {
            studentUpdate.setDealStatus("deal_980");
        }
        studentMapper.updateById(studentUpdate);

        // 6. Lifecycle event
        writeLifecycleEvent(transfer.getStudentId(), "transfer_accept", "流转接收", receiverId);
    }

    // ---- Reject Transfer ----

    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, String reason) {
        Long userId = StpUtil.getLoginIdAsLong();
        StuTransfer transfer = getById(id);
        if (transfer == null) throw BusinessException.param("流转单不存在");
        if (!"pending".equals(transfer.getStatus())) throw BusinessException.param("仅待接收可退回");
        if (!StringUtils.hasText(reason)) throw BusinessException.param("退回原因必填");

        // Admin_force type cannot be rejected
        if ("admin_force".equals(transfer.getTransferType())) {
            throw BusinessException.perm("管理员强制流转不可退回");
        }

        StuTransfer update = new StuTransfer();
        update.setId(id);
        update.setStatus("rejected");
        update.setRejectedAt(LocalDateTime.now());
        update.setRejectReason(reason);
        updateById(update);

        writeLog(id, "pending", "rejected", "reject", userId, reason);

        writeLifecycleEvent(transfer.getStudentId(), "transfer_reject", "流转退回", userId);
    }

    // ---- Cancel Transfer ----

    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id, String reason) {
        Long userId = StpUtil.getLoginIdAsLong();
        StuTransfer transfer = getById(id);
        if (transfer == null) throw BusinessException.param("流转单不存在");

        boolean isAdmin = StpUtil.getRoleList().contains("admin");
        boolean isInitiator = transfer.getInitiatorId() != null && transfer.getInitiatorId().equals(userId);

        if (!isAdmin && !isInitiator) {
            throw BusinessException.perm("仅发起人或管理员可取消");
        }

        if (!"draft".equals(transfer.getStatus()) && !"pending".equals(transfer.getStatus())) {
            throw BusinessException.param("仅草稿/待接收可取消");
        }

        String fromStatus = transfer.getStatus();
        StuTransfer update = new StuTransfer();
        update.setId(id);
        update.setStatus("cancelled");
        update.setCancelledAt(LocalDateTime.now());
        update.setCancelReason(reason);
        updateById(update);

        writeLog(id, fromStatus, "cancelled", "cancel", userId, reason);
    }

    // ---- Supervisor Assign (5.5) ----

    @Transactional(rollbackFor = Exception.class)
    public void supervisorAssign(Long transferId, Long newOwnerId) {
        Long supervisorId = StpUtil.getLoginIdAsLong();
        StuTransfer transfer = getById(transferId);
        if (transfer == null) throw BusinessException.param("流转单不存在");
        if (!"accepted".equals(transfer.getStatus())) throw BusinessException.param("流转单未接收");

        // Supervisor received and now assigns to a team member
        StuStudent student = studentMapper.selectById(transfer.getStudentId());

        // Close old owner_history (supervisor's)
        List<StuOwnerHistory> activeHistories = ownerHistoryMapper.selectList(
                new LambdaQueryWrapper<StuOwnerHistory>()
                        .eq(StuOwnerHistory::getStudentId, transfer.getStudentId())
                        .isNull(StuOwnerHistory::getEndedAt));
        for (StuOwnerHistory oh : activeHistories) {
            oh.setEndedAt(LocalDateTime.now());
            ownerHistoryMapper.updateById(oh);
        }

        Long newSupervisorId = findSupervisorId(newOwnerId);

        // New owner_history
        StuOwnerHistory newOH = new StuOwnerHistory();
        newOH.setStudentId(transfer.getStudentId());
        newOH.setOwnerId(newOwnerId);
        newOH.setSupervisorId(newSupervisorId != null ? newSupervisorId : supervisorId);
        newOH.setTeamId(student.getCurrentTeamId());
        newOH.setStage(student.getCurrentStage());
        newOH.setStartedAt(LocalDateTime.now());
        newOH.setSourceType("supervisor_assign");
        newOH.setSourceRefId(transferId);
        newOH.setOperatorId(supervisorId);
        ownerHistoryMapper.insert(newOH);

        // Update student
        StuStudent studentUpdate = new StuStudent();
        studentUpdate.setId(transfer.getStudentId());
        studentUpdate.setCurrentOwnerId(newOwnerId);
        studentUpdate.setCurrentSupervisorId(newSupervisorId != null ? newSupervisorId : supervisorId);
        studentMapper.updateById(studentUpdate);

        writeLifecycleEvent(transfer.getStudentId(), "supervisor_assign", "主管分配", supervisorId);
    }

    // ---- Admin Force (5.6) ----

    @Transactional(rollbackFor = Exception.class)
    public Long adminForce(TransferCreateDTO dto) {
        Long adminId = StpUtil.getLoginIdAsLong();
        if (!StpUtil.getRoleList().contains("admin")) {
            throw BusinessException.perm("仅管理员可强制调整");
        }

        StuStudent student = studentMapper.selectById(dto.getStudentId());
        if (student == null || student.getDeleted() == 1) throw BusinessException.param("学员不存在");

        StuTransfer transfer = new StuTransfer();
        transfer.setTransferNo(generateTransferNo());
        transfer.setStudentId(dto.getStudentId());
        transfer.setInitiatorId(adminId);
        transfer.setInitiatorTeamId(student.getCurrentTeamId());
        transfer.setFromOwnerId(student.getCurrentOwnerId());
        transfer.setFromStage(student.getCurrentStage());
        transfer.setToTeamId(dto.getToTeamId());
        transfer.setToOwnerId(dto.getToOwnerId());
        if (dto.getToOwnerId() != null) {
            transfer.setToSupervisorId(findSupervisorId(dto.getToOwnerId()));
        }
        transfer.setTransferType("admin_force");
        transfer.setTransferReason(dto.getTransferReason());
        transfer.setStatus("pending");
        transfer.setSubmittedAt(LocalDateTime.now());

        save(transfer);
        writeLog(transfer.getId(), null, "pending", "admin_force_create", adminId, dto.getTransferReason());

        // Auto-accept
        accept(transfer.getId());

        return transfer.getId();
    }

    // ---- Query ----

    public TransferVO getDetail(Long id) {
        StuTransfer transfer = getById(id);
        if (transfer == null || transfer.getDeleted() == 1) throw BusinessException.param("流转单不存在");

        TransferVO vo = toVO(transfer);

        // Logs
        List<StuTransferLog> logs = transferLogMapper.selectList(
                new LambdaQueryWrapper<StuTransferLog>()
                        .eq(StuTransferLog::getTransferId, id)
                        .orderByDesc(StuTransferLog::getCreatedAt));

        Map<Long, String> empNameMap = buildEmpNameMap();
        vo.setLogs(logs.stream().map(l -> {
            TransferLogVO lvo = new TransferLogVO();
            lvo.setId(l.getId());
            lvo.setTransferId(l.getTransferId());
            lvo.setFromStatus(l.getFromStatus());
            lvo.setToStatus(l.getToStatus());
            lvo.setAction(l.getAction());
            lvo.setOperatorId(l.getOperatorId());
            lvo.setOperatorName(empNameMap.getOrDefault(l.getOperatorId(), ""));
            lvo.setReason(l.getReason());
            lvo.setCreatedAt(l.getCreatedAt());
            return lvo;
        }).collect(Collectors.toList()));

        return vo;
    }

    public IPage<TransferVO> pageList(String status, String transferType, String keyword,
                                       Long initiatorId, Long toOwnerId,
                                       int pageNum, int pageSize) {
        Long userId = StpUtil.getLoginIdAsLong();
        boolean isAdmin = StpUtil.getRoleList().contains("admin");

        LambdaQueryWrapper<StuTransfer> wrapper = new LambdaQueryWrapper<StuTransfer>()
                .eq(StuTransfer::getDeleted, 0);

        if (StringUtils.hasText(status)) wrapper.eq(StuTransfer::getStatus, status);
        if (StringUtils.hasText(transferType)) wrapper.eq(StuTransfer::getTransferType, transferType);
        if (initiatorId != null) wrapper.eq(StuTransfer::getInitiatorId, initiatorId);
        if (toOwnerId != null) wrapper.eq(StuTransfer::getToOwnerId, toOwnerId);

        // Non-admin only see their own related transfers
        if (!isAdmin) {
            wrapper.and(w -> w.eq(StuTransfer::getInitiatorId, userId)
                    .or().eq(StuTransfer::getToOwnerId, userId)
                    .or().eq(StuTransfer::getToSupervisorId, userId));
        }

        wrapper.orderByDesc(StuTransfer::getCreatedAt);

        IPage<StuTransfer> page = page(new Page<>(pageNum, pageSize), wrapper);
        return page.convert(this::toVO);
    }

    public IPage<TransferVO> myPending(int pageNum, int pageSize) {
        Long userId = StpUtil.getLoginIdAsLong();

        LambdaQueryWrapper<StuTransfer> wrapper = new LambdaQueryWrapper<StuTransfer>()
                .eq(StuTransfer::getDeleted, 0)
                .eq(StuTransfer::getStatus, "pending")
                .and(w -> w.eq(StuTransfer::getToOwnerId, userId)
                        .or().eq(StuTransfer::getToSupervisorId, userId))
                .orderByDesc(StuTransfer::getSubmittedAt);

        IPage<StuTransfer> page = page(new Page<>(pageNum, pageSize), wrapper);
        return page.convert(this::toVO);
    }

    public IPage<TransferVO> myInitiated(int pageNum, int pageSize) {
        Long userId = StpUtil.getLoginIdAsLong();

        LambdaQueryWrapper<StuTransfer> wrapper = new LambdaQueryWrapper<StuTransfer>()
                .eq(StuTransfer::getDeleted, 0)
                .eq(StuTransfer::getInitiatorId, userId)
                .orderByDesc(StuTransfer::getCreatedAt);

        IPage<StuTransfer> page = page(new Page<>(pageNum, pageSize), wrapper);
        return page.convert(this::toVO);
    }

    // ---- Student Transfer History ----

    public List<TransferVO> getStudentTransferHistory(Long studentId) {
        List<StuTransfer> transfers = list(new LambdaQueryWrapper<StuTransfer>()
                .eq(StuTransfer::getStudentId, studentId)
                .eq(StuTransfer::getDeleted, 0)
                .orderByDesc(StuTransfer::getCreatedAt));
        return transfers.stream().map(this::toVO).collect(Collectors.toList());
    }

    // ---- Helper Methods ----

    private TransferVO toVO(StuTransfer t) {
        Map<Long, String> empNameMap = buildEmpNameMap();
        Map<Long, String> teamNameMap = buildTeamNameMap();

        TransferVO vo = new TransferVO();
        vo.setId(t.getId());
        vo.setTransferNo(t.getTransferNo());
        vo.setStudentId(t.getStudentId());
        vo.setInitiatorId(t.getInitiatorId());
        vo.setInitiatorName(empNameMap.getOrDefault(t.getInitiatorId(), ""));
        vo.setInitiatorTeamId(t.getInitiatorTeamId());
        vo.setInitiatorTeamName(teamNameMap.getOrDefault(t.getInitiatorTeamId(), ""));
        vo.setFromOwnerId(t.getFromOwnerId());
        vo.setFromOwnerName(empNameMap.getOrDefault(t.getFromOwnerId(), ""));
        vo.setFromStage(t.getFromStage());
        vo.setToTeamId(t.getToTeamId());
        vo.setToTeamName(teamNameMap.getOrDefault(t.getToTeamId(), ""));
        vo.setToOwnerId(t.getToOwnerId());
        vo.setToOwnerName(empNameMap.getOrDefault(t.getToOwnerId(), ""));
        vo.setToSupervisorId(t.getToSupervisorId());
        vo.setToSupervisorName(empNameMap.getOrDefault(t.getToSupervisorId(), ""));
        vo.setTransferType(t.getTransferType());
        vo.setTransferReason(t.getTransferReason());

        // Parse JSON arrays
        if (StringUtils.hasText(t.getCoreConcerns())) {
            vo.setCoreConcerns(parseJsonList(t.getCoreConcerns()));
        }
        if (StringUtils.hasText(t.getUserPersonality())) {
            vo.setUserPersonality(parseJsonList(t.getUserPersonality()));
        }
        if (StringUtils.hasText(t.getCurrentStatusSummary())) {
            vo.setCurrentStatusSummary(parseJsonList(t.getCurrentStatusSummary()));
        }

        vo.setRecommendedFollowup(t.getRecommendedFollowup());
        vo.setBestContactPoint(t.getBestContactPoint());
        vo.setStageSummary(t.getStageSummary());
        vo.setRiskAlert(t.getRiskAlert());
        vo.setNextStepAdvice(t.getNextStepAdvice());
        vo.setIsDealt(t.getIsDealt());
        vo.setOrderId(t.getOrderId());
        vo.setStatus(t.getStatus());
        vo.setSubmittedAt(t.getSubmittedAt());
        vo.setAcceptedAt(t.getAcceptedAt());
        vo.setRejectedAt(t.getRejectedAt());
        vo.setCancelledAt(t.getCancelledAt());
        vo.setRejectReason(t.getRejectReason());
        vo.setCancelReason(t.getCancelReason());
        vo.setRemark(t.getRemark());
        vo.setCreatedAt(t.getCreatedAt());

        // Student info
        StuStudent student = studentMapper.selectById(t.getStudentId());
        if (student != null) {
            vo.setStudentName(student.getName());
            vo.setStudentNo(student.getStudentNo());
            vo.setStudentPhone(student.getPhone());
        }

        return vo;
    }

    private void writeLog(Long transferId, String fromStatus, String toStatus, String action, Long operatorId, String reason) {
        StuTransferLog logEntry = new StuTransferLog();
        logEntry.setTransferId(transferId);
        logEntry.setFromStatus(fromStatus);
        logEntry.setToStatus(toStatus);
        logEntry.setAction(action);
        logEntry.setOperatorId(operatorId);
        logEntry.setReason(reason);
        logEntry.setCreatedAt(LocalDateTime.now());
        transferLogMapper.insert(logEntry);
    }

    private void writeLifecycleEvent(Long studentId, String eventType, String eventName, Long operatorId) {
        StuLifecycleEvent event = new StuLifecycleEvent();
        event.setStudentId(studentId);
        event.setEventType(eventType);
        event.setEventName(eventName);
        event.setEventTime(LocalDateTime.now());
        event.setOperatorId(operatorId);
        lifecycleEventMapper.insert(event);
    }

    private String resolveStage(StuTransfer transfer) {
        if ("deal_to_next".equals(transfer.getTransferType())) {
            return BizConstants.nextStage(transfer.getFromStage());
        }
        if (transfer.getToTeamId() != null) {
            return inferStageFromTeam(transfer.getToTeamId());
        }
        return transfer.getFromStage();
    }

    private String inferStageFromTeam(Long teamId) {
        Map<Long, String> teamNameMap = buildTeamNameMap();
        String teamName = teamNameMap.getOrDefault(teamId, "");
        return BizConstants.stageFromTeamName(teamName);
    }

    private Long findSupervisorId(Long memberId) {
        List<OrgSupervisorMember> relations = supervisorMemberMapper.selectList(
                new LambdaQueryWrapper<OrgSupervisorMember>()
                        .eq(OrgSupervisorMember::getMemberId, memberId)
                        .eq(OrgSupervisorMember::getStatus, "active")
                        .last("LIMIT 1"));
        return relations.isEmpty() ? null : relations.get(0).getSupervisorId();
    }

    private Map<Long, String> buildEmpNameMap() {
        List<SysEmployee> employees = employeeMapper.selectList(
                new LambdaQueryWrapper<SysEmployee>().eq(SysEmployee::getDeleted, 0));
        return employees.stream().collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName, (a, b) -> a));
    }

    private Map<Long, String> buildTeamNameMap() {
        List<OrgTeam> teams = teamMapper.selectList(
                new LambdaQueryWrapper<OrgTeam>().eq(OrgTeam::getDeleted, 0));
        return teams.stream().collect(Collectors.toMap(OrgTeam::getId, OrgTeam::getTeamName, (a, b) -> a));
    }

    private String generateTransferNo() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "T" + datePart;
        long count = count(new LambdaQueryWrapper<StuTransfer>().likeRight(StuTransfer::getTransferNo, prefix));
        return prefix + String.format("%06d", count + 1);
    }

    private String toJson(Object obj) {
        if (obj == null) return null;
        try { return objectMapper.writeValueAsString(obj); } catch (JsonProcessingException e) { return null; }
    }

    private List<String> parseJsonList(String json) {
        try { return objectMapper.readValue(json, new TypeReference<List<String>>() {}); } catch (Exception e) { return Collections.emptyList(); }
    }
}
