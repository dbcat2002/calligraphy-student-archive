package com.calligraphy.modules.student.service;

import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.calligraphy.common.constant.BizConstants;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.org.entity.OrgSupervisorMember;
import com.calligraphy.modules.org.mapper.OrgSupervisorMemberMapper;
import com.calligraphy.modules.org.mapper.OrgTeamMapper;
import com.calligraphy.modules.student.dto.StudentExcelRow;
import com.calligraphy.modules.student.dto.StudentImportDTO;
import com.calligraphy.modules.student.entity.*;
import com.calligraphy.modules.student.mapper.*;
import com.calligraphy.modules.log.entity.LogOperation;
import com.calligraphy.modules.log.service.LogOperationService;
import com.calligraphy.modules.student.vo.ImportBatchVO;
import com.calligraphy.modules.student.vo.ImportErrorVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StuImportBatchService {

    private final StuImportBatchMapper importBatchMapper;
    private final StuImportErrorMapper importErrorMapper;
    private final StuStudentMapper studentMapper;
    private final StuOwnerHistoryMapper ownerHistoryMapper;
    private final StuStageHistoryMapper stageHistoryMapper;
    private final StuLifecycleEventMapper lifecycleEventMapper;
    private final StuTagMapper tagMapper;
    private final StuStudentTagMapper studentTagMapper;
    private final SysEmployeeMapper employeeMapper;
    private final OrgSupervisorMemberMapper supervisorMemberMapper;
    private final LogOperationService logOperationService;

    // ---- Upload & Create Batch ----

    @Transactional(rollbackFor = Exception.class)
    public Long createBatch(StudentImportDTO dto, String fileName, String fileUrl) {
        Long operatorId = StpUtil.getLoginIdAsLong();

        StuImportBatch batch = new StuImportBatch();
        batch.setBatchNo(generateBatchNo());
        batch.setFileName(fileName);
        batch.setFileUrl(fileUrl);
        batch.setImportType("student");
        batch.setDefaultTeamId(dto.getDefaultTeamId());
        batch.setDefaultOwnerId(dto.getDefaultOwnerId());
        batch.setDefaultSupervisorId(dto.getDefaultSupervisorId());
        batch.setDefaultStage(dto.getDefaultStage());
        batch.setDefaultPeriod(dto.getDefaultPeriod());
        batch.setDefaultSourceChannel(dto.getDefaultSourceChannel());
        batch.setDuplicateStrategy(dto.getDuplicateStrategy() != null ? dto.getDuplicateStrategy() : "skip");
        batch.setTotalCount(0);
        batch.setSuccessCount(0);
        batch.setFailedCount(0);
        batch.setDuplicateCount(0);
        batch.setUnassignedCount(0);
        batch.setStatus("parsing");
        batch.setOperatorId(operatorId);
        batch.setStartedAt(LocalDateTime.now());

        importBatchMapper.insert(batch);
        return batch.getId();
    }

    @Async
    public void asyncParse(Long batchId) {
        StuImportBatch batch = importBatchMapper.selectById(batchId);
        if (batch == null) return;

        try {
            ImportContext ctx = new ImportContext(batch);

            EasyExcel.read(batch.getFileUrl(), StudentExcelRow.class, new ReadListener<StudentExcelRow>() {
                @Override
                public void invoke(StudentExcelRow row, AnalysisContext context) {
                    ctx.totalCount++;
                    int rowNum = context.readRowHolder().getRowIndex() + 1;
                    processRow(batch, row, rowNum, ctx);
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                    // done
                }
            }).sheet().doRead();

            // Update batch counts
            batch.setTotalCount(ctx.totalCount);
            batch.setSuccessCount(ctx.successCount);
            batch.setFailedCount(ctx.failedCount);
            batch.setDuplicateCount(ctx.duplicateCount);
            batch.setUnassignedCount(ctx.unassignedCount);
            batch.setStatus("done");
            batch.setFinishedAt(LocalDateTime.now());

            if (ctx.failedCount > 0) {
                batch.setErrorSummary(String.format("失败%d条: %s", ctx.failedCount,
                        ctx.errorTypeCount.entrySet().stream()
                                .map(e -> e.getKey() + " " + e.getValue() + "条")
                                .collect(Collectors.joining("、"))));
            }

            importBatchMapper.updateById(batch);

            recordImportFinishLog(batchId, batch.getOperatorId(), ctx.totalCount, ctx.successCount,
                    ctx.duplicateCount, ctx.failedCount, true, null);

        } catch (Exception e) {
            log.error("Import batch {} failed", batchId, e);
            batch.setStatus("failed");
            batch.setErrorSummary("解析异常: " + e.getMessage());
            batch.setFinishedAt(LocalDateTime.now());
            importBatchMapper.updateById(batch);

            recordImportFinishLog(batchId, batch.getOperatorId(), 0, 0, 0, 0, false, e.getMessage());
        }
    }

    private void recordImportFinishLog(Long batchId, Long operatorId, int total, int success,
                                       int duplicate, int failed, boolean successFlag, String failReason) {
        try {
            LogOperation logEntry = new LogOperation();
            logEntry.setRequestId(UUID.randomUUID().toString().replace("-", ""));
            logEntry.setAction("import_finish");
            logEntry.setTargetType("student_import");
            logEntry.setTargetId(batchId);
            logEntry.setOperatorId(operatorId);
            logEntry.setSuccess(successFlag);
            logEntry.setFailReason(failReason);
            logEntry.setCreatedAt(LocalDateTime.now());
            logEntry.setRemark(String.format("total=%d,success=%d,duplicate=%d,failed=%d",
                    total, success, duplicate, failed));
            SysEmployee emp = employeeMapper.selectById(operatorId);
            if (emp != null) logEntry.setOperatorName(emp.getRealName());
            logOperationService.saveAsync(logEntry);
        } catch (Exception ex) {
            log.warn("Failed to record import_finish log", ex);
        }
    }

    // ---- Process Each Row ----

    private void processRow(StuImportBatch batch, StudentExcelRow row, int rowNum, ImportContext ctx) {
        // 1. Validate required fields
        String validationError = validateRow(row);
        if (validationError != null) {
            saveError(batch.getId(), rowNum, row, "missing_required", validationError, ctx);
            return;
        }

        // 2. Validate owner account if provided
        SysEmployee rowOwner = null;
        if (StringUtils.hasText(row.getOwnerAccount())) {
            rowOwner = findEmployeeByUsername(row.getOwnerAccount());
            if (rowOwner == null) {
                saveError(batch.getId(), rowNum, row, "owner_not_found",
                        "\"" + row.getOwnerAccount() + "\" 不是有效用户账号", ctx);
                return;
            }
        }

        // 3. Check duplicates
        StuStudent existing = findDuplicate(row);
        if (existing != null) {
            handleDuplicate(batch, existing, row, rowNum, ctx);
            return;
        }

        // 4. Resolve owner
        ResolvedOwner resolved = resolveOwner(batch, rowOwner, row);
        if (resolved.error != null) {
            saveError(batch.getId(), rowNum, row, resolved.errorType, resolved.error, ctx);
            return;
        }

        // 5. Insert student + histories in transaction
        try {
            insertStudentWithHistory(batch, row, resolved, rowNum, ctx);
        } catch (Exception e) {
            log.error("Failed to insert student at row {}", rowNum, e);
            saveError(batch.getId(), rowNum, row, "insert_error", "入库失败: " + e.getMessage(), ctx);
        }
    }

    private String validateRow(StudentExcelRow row) {
        if (!StringUtils.hasText(row.getName())) {
            if (!StringUtils.hasText(row.getPhone()) && !StringUtils.hasText(row.getWechatId())
                    && !StringUtils.hasText(row.getExternalCustomerId())) {
                return "缺失\"姓名\"且未提供手机号/微信号/企微ID 任一识别字段";
            }
        }
        if (StringUtils.hasText(row.getPhone()) && !row.getPhone().matches("^1[3-9]\\d{9}$")) {
            return "手机号格式不正确（应为 11 位）";
        }
        return null;
    }

    // ---- Duplicate Detection ----

    private StuStudent findDuplicate(StudentExcelRow row) {
        LambdaQueryWrapper<StuStudent> wrapper = new LambdaQueryWrapper<StuStudent>()
                .eq(StuStudent::getDeleted, 0);

        // Priority: external_customer_id > phone > wechat_id
        if (StringUtils.hasText(row.getExternalCustomerId())) {
            wrapper.eq(StuStudent::getExternalCustomerId, row.getExternalCustomerId());
            List<StuStudent> list = studentMapper.selectList(wrapper);
            if (!list.isEmpty()) return list.get(0);
        }

        if (StringUtils.hasText(row.getPhone())) {
            LambdaQueryWrapper<StuStudent> phoneWrapper = new LambdaQueryWrapper<StuStudent>()
                    .eq(StuStudent::getDeleted, 0)
                    .eq(StuStudent::getPhone, row.getPhone());
            List<StuStudent> list = studentMapper.selectList(phoneWrapper);
            if (!list.isEmpty()) return list.get(0);
        }

        if (StringUtils.hasText(row.getWechatId())) {
            LambdaQueryWrapper<StuStudent> wechatWrapper = new LambdaQueryWrapper<StuStudent>()
                    .eq(StuStudent::getDeleted, 0)
                    .eq(StuStudent::getWechatId, row.getWechatId());
            List<StuStudent> list = studentMapper.selectList(wechatWrapper);
            if (!list.isEmpty()) return list.get(0);
        }

        // Fuzzy: wechat_nickname + source_channel + ±30 days created_at
        if (StringUtils.hasText(row.getWechatNickname()) && StringUtils.hasText(row.getSourceChannel())) {
            LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
            LambdaQueryWrapper<StuStudent> fuzzyWrapper = new LambdaQueryWrapper<StuStudent>()
                    .eq(StuStudent::getDeleted, 0)
                    .eq(StuStudent::getWechatNickname, row.getWechatNickname())
                    .eq(StuStudent::getSourceChannel, row.getSourceChannel())
                    .ge(StuStudent::getCreatedAt, thirtyDaysAgo);
            List<StuStudent> list = studentMapper.selectList(fuzzyWrapper);
            if (!list.isEmpty()) return list.get(0);
        }

        return null;
    }

    private void handleDuplicate(StuImportBatch batch, StuStudent existing, StudentExcelRow row, int rowNum, ImportContext ctx) {
        Long operatorId = batch.getOperatorId();

        // Scenario 3: already in advanced stage
        if (!BizConstants.STAGE_TRAINING.equals(existing.getCurrentStage())) {
            String stageLabel = stageLabel(existing.getCurrentStage());
            saveError(batch.getId(), rowNum, row, "duplicate_advanced_stage",
                    "该学员已进入" + stageLabel + "阶段，请用商机/标签/服务记录承载新信息", ctx);
            return;
        }

        // Scenario 2: in someone else's hands
        if (existing.getCurrentOwnerId() != null && !existing.getCurrentOwnerId().equals(operatorId)) {
            // Check if operator is supervisor of the current owner
            boolean isSupervisor = isSupervisorOf(operatorId, existing.getCurrentOwnerId());
            if (!isSupervisor) {
                String ownerName = getEmployeeName(existing.getCurrentOwnerId());
                String ownerStage = stageLabel(existing.getCurrentStage());
                saveError(batch.getId(), rowNum, row, "duplicate_other_owner",
                        "已在 " + ownerName + " 手中（" + ownerStage + "），需走流转流程", ctx);
                return;
            }
        }

        // Scenario 1: in own or subordinate's hands - handle by duplicate_strategy
        ctx.duplicateCount++;
        String strategy = batch.getDuplicateStrategy();
        if ("skip".equals(strategy)) {
            // Just count, don't modify
            return;
        }

        if ("update".equals(strategy)) {
            // Update basic fields only, don't change owner
            updateBasicFields(existing, row);
            return;
        }

        // "prompt" strategy - treat as error requiring manual decision
        saveError(batch.getId(), rowNum, row, "duplicate_prompt",
                "重复学员，需手动确认处理方式", ctx);
    }

    // ---- Resolve Owner (Binding Priority Algorithm 6.4.3) ----

    private ResolvedOwner resolveOwner(StuImportBatch batch, SysEmployee rowOwner, StudentExcelRow row) {
        ResolvedOwner result = new ResolvedOwner();

        if (rowOwner != null) {
            result.ownerId = rowOwner.getId();
            result.supervisorId = findSupervisorId(rowOwner.getId());
            result.teamId = batch.getDefaultTeamId();
            return result;
        }

        if (batch.getDefaultOwnerId() != null) {
            result.ownerId = batch.getDefaultOwnerId();
            result.supervisorId = batch.getDefaultSupervisorId() != null
                    ? batch.getDefaultSupervisorId()
                    : findSupervisorId(batch.getDefaultOwnerId());
            result.teamId = batch.getDefaultTeamId();
            return result;
        }

        // No owner matched → unassigned pool
        result.ownerId = null;
        result.supervisorId = null;
        result.teamId = batch.getDefaultTeamId();
        result.unassigned = true;
        return result;
    }

    // ---- Insert Student + Histories ----

    @Transactional(rollbackFor = Exception.class)
    public void insertStudentWithHistory(StuImportBatch batch, StudentExcelRow row, ResolvedOwner resolved, int rowNum, ImportContext ctx) {
        Long operatorId = batch.getOperatorId();

        StuStudent student = new StuStudent();
        student.setName(row.getName());
        student.setWechatNickname(row.getWechatNickname());
        student.setPhone(row.getPhone());
        student.setWechatId(row.getWechatId());
        student.setExternalCustomerId(row.getExternalCustomerId());
        student.setCity(row.getCity());
        student.setAgeRange(row.getAgeRange());
        student.setSourceChannel(StringUtils.hasText(row.getSourceChannel()) ? row.getSourceChannel() : batch.getDefaultSourceChannel());
        student.setGender(row.getGender());
        student.setAge(row.getAge());
        if (StringUtils.hasText(row.getBirthday())) {
            try { student.setBirthday(LocalDate.parse(row.getBirthday())); } catch (Exception ignored) {}
        }
        student.setOccupation(row.getOccupation());
        student.setMaritalStatus(row.getMaritalStatus());
        if (StringUtils.hasText(row.getIsRetired())) {
            student.setIsRetired("是".equals(row.getIsRetired()) ? 1 : 0);
        }
        student.setFreeTimeSlots(row.getFreeTimeSlots());
        if (StringUtils.hasText(row.getMemberDockingDate())) {
            try { student.setMemberDockingDate(LocalDate.parse(row.getMemberDockingDate())); } catch (Exception ignored) {}
        }
        student.setInitialOverview(row.getInitialOverview());
        student.setUserStatus(row.getUserStatus());
        student.setActivityLevel(row.getActivityLevel());
        student.setServiceParticipation(row.getServiceParticipation());
        student.setClassIntegration(row.getClassIntegration());
        student.setCurrentSatisfaction(row.getCurrentSatisfaction());
        student.setPaymentAbility(row.getPaymentAbility());
        student.setPriceSensitivity(row.getPriceSensitivity());
        student.setInterestedMemberBenefit(row.getInterestedMemberBenefit());

        // Attribution
        student.setCurrentStage(batch.getDefaultStage());
        student.setCurrentTeamId(resolved.teamId);
        student.setCurrentOwnerId(resolved.ownerId);
        student.setCurrentSupervisorId(resolved.supervisorId);
        student.setTrainingCampPeriod(StringUtils.hasText(row.getTrainingCampPeriod()) ? row.getTrainingCampPeriod() : batch.getDefaultPeriod());
        student.setAssignmentStatus(resolved.unassigned ? "unassigned" : "assigned");
        student.setEnrollmentDate(LocalDate.now());
        student.setDealStatus("none");
        student.setRiskStatus("normal");
        student.setIntentLevel("C");
        student.setRemark(row.getRemark());
        student.setStudentNo(generateStudentNo());

        studentMapper.insert(student);

        // Owner history
        if (resolved.ownerId != null) {
            StuOwnerHistory oh = new StuOwnerHistory();
            oh.setStudentId(student.getId());
            oh.setOwnerId(resolved.ownerId);
            oh.setSupervisorId(resolved.supervisorId);
            oh.setTeamId(resolved.teamId);
            oh.setStage(batch.getDefaultStage());
            oh.setStartedAt(LocalDateTime.now());
            oh.setSourceType("initial");
            oh.setSourceRefId(batch.getId());
            oh.setOperatorId(operatorId);
            ownerHistoryMapper.insert(oh);
        }

        // Stage history
        StuStageHistory sh = new StuStageHistory();
        sh.setStudentId(student.getId());
        sh.setStage(batch.getDefaultStage());
        sh.setTeamId(resolved.teamId);
        sh.setOwnerId(resolved.ownerId);
        sh.setPeriod(student.getTrainingCampPeriod());
        sh.setStartedAt(LocalDateTime.now());
        sh.setSourceType("initial");
        sh.setSourceRefId(batch.getId());
        stageHistoryMapper.insert(sh);

        // Lifecycle event
        StuLifecycleEvent event = new StuLifecycleEvent();
        event.setStudentId(student.getId());
        event.setEventType("import");
        event.setEventName("学员导入");
        event.setEventTime(LocalDateTime.now());
        event.setRefId(batch.getId());
        event.setRefType("import_batch");
        event.setOperatorId(operatorId);
        lifecycleEventMapper.insert(event);

        // Tags
        if (StringUtils.hasText(row.getTags())) {
            saveTags(student.getId(), row.getTags(), operatorId);
        }

        if (resolved.unassigned) {
            ctx.unassignedCount++;
        }
        ctx.successCount++;
    }

    // ---- Batch Query ----

    public IPage<ImportBatchVO> pageList(int pageNum, int pageSize) {
        IPage<StuImportBatch> page = importBatchMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<StuImportBatch>()
                        .eq(StuImportBatch::getImportType, "student")
                        .orderByDesc(StuImportBatch::getCreatedAt));

        Map<Long, String> empNameMap = buildEmpNameMap();

        return page.convert(b -> toBatchVO(b, empNameMap));
    }

    public ImportBatchVO getBatchDetail(Long batchId) {
        StuImportBatch batch = importBatchMapper.selectById(batchId);
        if (batch == null) throw BusinessException.param("批次不存在");
        return toBatchVO(batch, buildEmpNameMap());
    }

    public IPage<ImportErrorVO> getErrorList(Long batchId, int pageNum, int pageSize) {
        IPage<StuImportError> page = importErrorMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<StuImportError>()
                        .eq(StuImportError::getBatchId, batchId)
                        .orderByAsc(StuImportError::getRowNumber));

        return page.convert(e -> {
            ImportErrorVO vo = new ImportErrorVO();
            vo.setId(e.getId());
            vo.setBatchId(e.getBatchId());
            vo.setRowNumber(e.getRowNumber());
            vo.setRawData(e.getRawData());
            vo.setErrorType(e.getErrorType());
            vo.setErrorMessage(e.getErrorMessage());
            vo.setCreatedAt(e.getCreatedAt());
            return vo;
        });
    }

    public List<StuImportError> getAllErrors(Long batchId) {
        return importErrorMapper.selectList(
                new LambdaQueryWrapper<StuImportError>()
                        .eq(StuImportError::getBatchId, batchId)
                        .orderByAsc(StuImportError::getRowNumber));
    }

    // ---- Batch Assign (Unassigned Pool) ----

    @Transactional(rollbackFor = Exception.class)
    public void batchAssign(List<Long> studentIds, Long ownerId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        Long supervisorId = findSupervisorId(ownerId);

        for (Long studentId : studentIds) {
            StuStudent student = studentMapper.selectById(studentId);
            if (student == null || student.getDeleted() == 1) continue;
            if (!"unassigned".equals(student.getAssignmentStatus())) continue;

            // Update student
            StuStudent update = new StuStudent();
            update.setId(studentId);
            update.setCurrentOwnerId(ownerId);
            update.setCurrentSupervisorId(supervisorId);
            update.setAssignmentStatus("assigned");
            studentMapper.updateById(update);

            // Owner history
            StuOwnerHistory oh = new StuOwnerHistory();
            oh.setStudentId(studentId);
            oh.setOwnerId(ownerId);
            oh.setSupervisorId(supervisorId);
            oh.setTeamId(student.getCurrentTeamId());
            oh.setStage(student.getCurrentStage());
            oh.setStartedAt(LocalDateTime.now());
            oh.setSourceType("supervisor_assign");
            oh.setOperatorId(operatorId);
            ownerHistoryMapper.insert(oh);

            // Lifecycle event
            StuLifecycleEvent event = new StuLifecycleEvent();
            event.setStudentId(studentId);
            event.setEventType("assign");
            event.setEventName("主管分配");
            event.setEventTime(LocalDateTime.now());
            event.setOperatorId(operatorId);
            lifecycleEventMapper.insert(event);
        }
    }

    // ---- Helper Methods ----

    private void saveError(Long batchId, int rowNum, StudentExcelRow row, String errorType, String errorMessage, ImportContext ctx) {
        ctx.failedCount++;
        ctx.errorTypeCount.merge(errorType, 1, Integer::sum);

        StuImportError error = new StuImportError();
        error.setBatchId(batchId);
        error.setRowNumber(rowNum);
        error.setRawData(buildRawDataSnapshot(row));
        error.setErrorType(errorType);
        error.setErrorMessage(errorMessage);
        error.setCreatedAt(LocalDateTime.now());
        importErrorMapper.insert(error);
    }

    private String buildRawDataSnapshot(StudentExcelRow row) {
        StringBuilder sb = new StringBuilder();
        if (StringUtils.hasText(row.getName())) sb.append("姓名:").append(row.getName()).append("; ");
        if (StringUtils.hasText(row.getPhone())) sb.append("手机号:").append(row.getPhone()).append("; ");
        if (StringUtils.hasText(row.getWechatId())) sb.append("微信号:").append(row.getWechatId()).append("; ");
        if (StringUtils.hasText(row.getWechatNickname())) sb.append("昵称:").append(row.getWechatNickname()).append("; ");
        if (StringUtils.hasText(row.getOwnerAccount())) sb.append("负责人账号:").append(row.getOwnerAccount());
        return sb.toString();
    }

    private void updateBasicFields(StuStudent existing, StudentExcelRow row) {
        StuStudent update = new StuStudent();
        update.setId(existing.getId());
        if (StringUtils.hasText(row.getCity())) update.setCity(row.getCity());
        if (StringUtils.hasText(row.getAgeRange())) update.setAgeRange(row.getAgeRange());
        if (StringUtils.hasText(row.getRemark())) update.setRemark(row.getRemark());
        if (StringUtils.hasText(row.getWechatNickname())) update.setWechatNickname(row.getWechatNickname());
        if (StringUtils.hasText(row.getGender())) update.setGender(row.getGender());
        if (row.getAge() != null) update.setAge(row.getAge());
        if (StringUtils.hasText(row.getOccupation())) update.setOccupation(row.getOccupation());
        if (StringUtils.hasText(row.getMaritalStatus())) update.setMaritalStatus(row.getMaritalStatus());
        studentMapper.updateById(update);
    }

    private void saveTags(Long studentId, String tagsStr, Long operatorId) {
        String[] tagNames = tagsStr.split("[;；]");
        for (String tagName : tagNames) {
            String trimmed = tagName.trim();
            if (trimmed.isEmpty()) continue;
            List<StuTag> tags = tagMapper.selectList(
                    new LambdaQueryWrapper<StuTag>()
                            .eq(StuTag::getTagName, trimmed)
                            .eq(StuTag::getDeleted, 0)
                            .last("LIMIT 1"));
            if (tags.isEmpty()) continue;
            StuStudentTag st = new StuStudentTag();
            st.setStudentId(studentId);
            st.setTagId(tags.get(0).getId());
            st.setSourceType("manual");
            studentTagMapper.insert(st);
        }
    }

    private SysEmployee findEmployeeByUsername(String username) {
        List<SysEmployee> list = employeeMapper.selectList(
                new LambdaQueryWrapper<SysEmployee>()
                        .eq(SysEmployee::getUsername, username)
                        .eq(SysEmployee::getStatus, 1)
                        .eq(SysEmployee::getDeleted, 0)
                        .last("LIMIT 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    private Long findSupervisorId(Long memberId) {
        List<OrgSupervisorMember> relations = supervisorMemberMapper.selectList(
                new LambdaQueryWrapper<OrgSupervisorMember>()
                        .eq(OrgSupervisorMember::getMemberId, memberId)
                        .eq(OrgSupervisorMember::getStatus, "active")
                        .last("LIMIT 1"));
        return relations.isEmpty() ? null : relations.get(0).getSupervisorId();
    }

    private boolean isSupervisorOf(Long supervisorId, Long memberId) {
        List<OrgSupervisorMember> relations = supervisorMemberMapper.selectList(
                new LambdaQueryWrapper<OrgSupervisorMember>()
                        .eq(OrgSupervisorMember::getSupervisorId, supervisorId)
                        .eq(OrgSupervisorMember::getMemberId, memberId)
                        .eq(OrgSupervisorMember::getStatus, "active"));
        return !relations.isEmpty();
    }

    private String getEmployeeName(Long employeeId) {
        if (employeeId == null) return "";
        SysEmployee emp = employeeMapper.selectById(employeeId);
        return emp != null ? emp.getRealName() : "";
    }

    private Map<Long, String> buildEmpNameMap() {
        List<SysEmployee> employees = employeeMapper.selectList(
                new LambdaQueryWrapper<SysEmployee>().eq(SysEmployee::getDeleted, 0));
        return employees.stream().collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName, (a, b) -> a));
    }

    private String generateBatchNo() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "IB" + datePart;
        long count = importBatchMapper.selectCount(
                new LambdaQueryWrapper<StuImportBatch>().likeRight(StuImportBatch::getBatchNo, prefix));
        return prefix + String.format("%04d", count + 1);
    }

    private String generateStudentNo() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "S" + datePart;
        long count = studentMapper.selectCount(
                new LambdaQueryWrapper<StuStudent>().likeRight(StuStudent::getStudentNo, prefix));
        return prefix + String.format("%05d", count + 1);
    }

    private String stageLabel(String stage) {
        String name = BizConstants.stageName(stage);
        return name != null ? name : stage;
    }

    private ImportBatchVO toBatchVO(StuImportBatch b, Map<Long, String> empNameMap) {
        ImportBatchVO vo = new ImportBatchVO();
        vo.setId(b.getId());
        vo.setBatchNo(b.getBatchNo());
        vo.setFileName(b.getFileName());
        vo.setImportType(b.getImportType());
        vo.setDefaultTeamId(b.getDefaultTeamId());
        vo.setDefaultOwnerId(b.getDefaultOwnerId());
        vo.setDefaultOwnerName(empNameMap.getOrDefault(b.getDefaultOwnerId(), ""));
        vo.setDefaultSupervisorId(b.getDefaultSupervisorId());
        vo.setDefaultSupervisorName(empNameMap.getOrDefault(b.getDefaultSupervisorId(), ""));
        vo.setDefaultStage(b.getDefaultStage());
        vo.setDefaultPeriod(b.getDefaultPeriod());
        vo.setDefaultSourceChannel(b.getDefaultSourceChannel());
        vo.setDuplicateStrategy(b.getDuplicateStrategy());
        vo.setTotalCount(b.getTotalCount());
        vo.setSuccessCount(b.getSuccessCount());
        vo.setFailedCount(b.getFailedCount());
        vo.setDuplicateCount(b.getDuplicateCount());
        vo.setUnassignedCount(b.getUnassignedCount());
        vo.setStatus(b.getStatus());
        vo.setOperatorId(b.getOperatorId());
        vo.setOperatorName(empNameMap.getOrDefault(b.getOperatorId(), ""));
        vo.setStartedAt(b.getStartedAt());
        vo.setFinishedAt(b.getFinishedAt());
        vo.setErrorSummary(b.getErrorSummary());
        vo.setCreatedAt(b.getCreatedAt());
        return vo;
    }

    // ---- Inner Classes ----

    private static class ImportContext {
        int totalCount;
        int successCount;
        int failedCount;
        int duplicateCount;
        int unassignedCount;
        final Map<String, Integer> errorTypeCount = new LinkedHashMap<>();

        ImportContext(StuImportBatch batch) {
            this.totalCount = 0;
            this.successCount = batch.getSuccessCount() != null ? batch.getSuccessCount() : 0;
            this.failedCount = batch.getFailedCount() != null ? batch.getFailedCount() : 0;
            this.duplicateCount = batch.getDuplicateCount() != null ? batch.getDuplicateCount() : 0;
            this.unassignedCount = batch.getUnassignedCount() != null ? batch.getUnassignedCount() : 0;
        }
    }

    private static class ResolvedOwner {
        Long ownerId;
        Long supervisorId;
        Long teamId;
        boolean unassigned;
        String error;
        String errorType;
    }
}
