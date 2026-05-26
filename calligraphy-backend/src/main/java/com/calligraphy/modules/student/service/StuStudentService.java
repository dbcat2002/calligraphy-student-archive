package com.calligraphy.modules.student.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.org.entity.OrgSupervisorMember;
import com.calligraphy.modules.org.entity.OrgTeam;
import com.calligraphy.modules.org.mapper.OrgSupervisorMemberMapper;
import com.calligraphy.modules.org.mapper.OrgTeamMapper;
import com.calligraphy.modules.student.dto.BatchAssignDTO;
import com.calligraphy.modules.student.dto.StudentCreateDTO;
import com.calligraphy.modules.student.dto.StudentQueryDTO;
import com.calligraphy.modules.student.dto.StudentUpdateDTO;
import com.calligraphy.modules.student.entity.*;
import com.calligraphy.modules.student.mapper.*;
import com.calligraphy.modules.student.vo.*;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import com.calligraphy.security.StudentPermissionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StuStudentService extends ServiceImpl<StuStudentMapper, StuStudent> {

    private final StuTagMapper tagMapper;
    private final StuStudentTagMapper studentTagMapper;
    private final StuOwnerHistoryMapper ownerHistoryMapper;
    private final StuStageHistoryMapper stageHistoryMapper;
    private final StuServiceRecordMapper serviceRecordMapper;
    private final StuLifecycleEventMapper lifecycleEventMapper;
    private final StuGiftProductMapper giftProductMapper;
    private final SysEmployeeMapper employeeMapper;
    private final OrgTeamMapper teamMapper;
    private final OrgSupervisorMemberMapper supervisorMemberMapper;
    private final StudentPermissionChecker permissionChecker;

    public IPage<StudentListVO> pageList(StudentQueryDTO dto) {
        LambdaQueryWrapper<StuStudent> wrapper = new LambdaQueryWrapper<StuStudent>()
                .eq(StuStudent::getDeleted, 0);

        if (StringUtils.hasText(dto.getKeyword())) {
            String kw = dto.getKeyword();
            wrapper.and(w -> w.like(StuStudent::getName, kw)
                    .or().like(StuStudent::getWechatNickname, kw)
                    .or().like(StuStudent::getPhone, kw));
        }
        if (StringUtils.hasText(dto.getCurrentStage())) {
            wrapper.eq(StuStudent::getCurrentStage, dto.getCurrentStage());
        }
        if (dto.getTeamId() != null) {
            wrapper.eq(StuStudent::getCurrentTeamId, dto.getTeamId());
        }
        if (dto.getOwnerId() != null) {
            wrapper.eq(StuStudent::getCurrentOwnerId, dto.getOwnerId());
        }
        if (StringUtils.hasText(dto.getIntentLevel())) {
            wrapper.eq(StuStudent::getIntentLevel, dto.getIntentLevel());
        }
        if (StringUtils.hasText(dto.getRiskStatus())) {
            wrapper.eq(StuStudent::getRiskStatus, dto.getRiskStatus());
        }
        if (StringUtils.hasText(dto.getDealStatus())) {
            wrapper.eq(StuStudent::getDealStatus, dto.getDealStatus());
        }
        if (StringUtils.hasText(dto.getUserStatus())) {
            wrapper.eq(StuStudent::getUserStatus, dto.getUserStatus());
        }
        if (StringUtils.hasText(dto.getAssignmentStatus())) {
            wrapper.eq(StuStudent::getAssignmentStatus, dto.getAssignmentStatus());
        }
        if (StringUtils.hasText(dto.getTrainingCampPeriod())) {
            wrapper.like(StuStudent::getTrainingCampPeriod, dto.getTrainingCampPeriod());
        }
        if (StringUtils.hasText(dto.getSourceChannel())) {
            wrapper.eq(StuStudent::getSourceChannel, dto.getSourceChannel());
        }

        wrapper.orderByDesc(StuStudent::getCreatedAt);

        IPage<StuStudent> page = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);

        // Build name maps
        Map<Long, String> empNameMap = buildEmpNameMap();
        Map<Long, String> teamNameMap = buildTeamNameMap();

        // Build student tag map
        List<Long> studentIds = page.getRecords().stream().map(StuStudent::getId).collect(Collectors.toList());
        Map<Long, List<TagBriefVO>> tagMap = buildStudentTagMap(studentIds);

        return page.convert(s -> {
            StudentListVO vo = new StudentListVO();
            vo.setId(s.getId());
            vo.setStudentNo(s.getStudentNo());
            vo.setName(s.getName());
            vo.setWechatNickname(s.getWechatNickname());
            vo.setPhone(s.getPhone());
            vo.setCurrentStage(s.getCurrentStage());
            vo.setCurrentTeamName(teamNameMap.getOrDefault(s.getCurrentTeamId(), ""));
            vo.setCurrentOwnerName(empNameMap.getOrDefault(s.getCurrentOwnerId(), ""));
            vo.setCurrentSupervisorName(empNameMap.getOrDefault(s.getCurrentSupervisorId(), ""));
            vo.setIntentLevel(s.getIntentLevel());
            vo.setDealStatus(s.getDealStatus());
            vo.setUserStatus(s.getUserStatus());
            vo.setRiskStatus(s.getRiskStatus());
            vo.setAssignmentStatus(s.getAssignmentStatus());
            vo.setTags(tagMap.getOrDefault(s.getId(), Collections.emptyList()));
            vo.setLastFollowupAt(s.getLastFollowupAt());
            return vo;
        });
    }

    public StudentDetailVO getDetail(Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        StudentPermissionChecker.PermissionLevel level = permissionChecker.canView(userId, id);
        if (level == StudentPermissionChecker.PermissionLevel.DENY) {
            throw BusinessException.perm("无权查看该学员");
        }

        StuStudent s = getById(id);
        if (s == null || s.getDeleted() == 1) {
            throw BusinessException.param("学员不存在");
        }

        Map<Long, String> empNameMap = buildEmpNameMap();
        Map<Long, String> teamNameMap = buildTeamNameMap();

        StudentDetailVO vo = new StudentDetailVO();
        // Basic fields
        vo.setId(s.getId());
        vo.setStudentNo(s.getStudentNo());
        vo.setName(s.getName());
        vo.setWechatNickname(s.getWechatNickname());
        vo.setPhone(s.getPhone());
        vo.setWechatId(s.getWechatId());
        vo.setExternalCustomerId(s.getExternalCustomerId());
        vo.setCity(s.getCity());
        vo.setAgeRange(s.getAgeRange());
        vo.setSourceChannel(s.getSourceChannel());
        vo.setGender(s.getGender());
        vo.setAge(s.getAge());
        vo.setBirthday(s.getBirthday());
        vo.setOccupation(s.getOccupation());
        vo.setMaritalStatus(s.getMaritalStatus());
        vo.setIsRetired(s.getIsRetired());
        vo.setFreeTimeSlots(s.getFreeTimeSlots());
        vo.setMemberDockingDate(s.getMemberDockingDate());
        vo.setInitialOverview(s.getInitialOverview());
        // Attribution
        vo.setCurrentStage(s.getCurrentStage());
        vo.setCurrentTeamId(s.getCurrentTeamId());
        vo.setCurrentTeamName(teamNameMap.getOrDefault(s.getCurrentTeamId(), ""));
        vo.setCurrentOwnerId(s.getCurrentOwnerId());
        vo.setCurrentOwnerName(empNameMap.getOrDefault(s.getCurrentOwnerId(), ""));
        vo.setCurrentSupervisorId(s.getCurrentSupervisorId());
        vo.setCurrentSupervisorName(empNameMap.getOrDefault(s.getCurrentSupervisorId(), ""));
        vo.setTrainingCampPeriod(s.getTrainingCampPeriod());
        vo.setAssignmentStatus(s.getAssignmentStatus());
        vo.setUserStatus(s.getUserStatus());
        vo.setEnrollmentDate(s.getEnrollmentDate());
        vo.setRiskStatus(s.getRiskStatus());
        vo.setIntentLevel(s.getIntentLevel());
        vo.setDealStatus(s.getDealStatus());
        vo.setPurchasedProducts(s.getPurchasedProducts());
        // Activity
        vo.setActivityLevel(s.getActivityLevel());
        vo.setServiceParticipation(s.getServiceParticipation());
        vo.setClassIntegration(s.getClassIntegration());
        vo.setCurrentSatisfaction(s.getCurrentSatisfaction());
        vo.setBestPoint(s.getBestPoint());
        vo.setWorstPoint(s.getWorstPoint());
        vo.setTeacherTrust(s.getTeacherTrust());
        vo.setClassTeacherTrust(s.getClassTeacherTrust());
        vo.setCommunityBelonging(s.getCommunityBelonging());
        vo.setWillingToShare(s.getWillingToShare());
        vo.setSpreadWillingness(s.getSpreadWillingness());
        vo.setEmotionalValueNeed(s.getEmotionalValueNeed());
        vo.setCompanionshipNeed(s.getCompanionshipNeed());
        // Payment
        vo.setPaymentAbility(s.getPaymentAbility());
        vo.setNeedFocusFollowup(s.getNeedFocusFollowup());
        vo.setHistoricalConsumption(s.getHistoricalConsumption());
        vo.setPriceSensitivity(s.getPriceSensitivity());
        vo.setHighTicketAcceptance(s.getHighTicketAcceptance());
        vo.setSuitableAsCase(s.getSuitableAsCase());
        vo.setInterestedMemberBenefit(s.getInterestedMemberBenefit());
        // Other
        vo.setRemark(s.getRemark());
        vo.setLastFollowupAt(s.getLastFollowupAt());
        vo.setCreatedAt(s.getCreatedAt());

        // Tags by category
        Map<Long, List<TagBriefVO>> tagMap = buildStudentTagMap(List.of(id));
        List<TagBriefVO> tags = tagMap.getOrDefault(id, Collections.emptyList());
        Map<String, List<TagBriefVO>> byCategory = tags.stream()
                .collect(Collectors.groupingBy(TagBriefVO::getTagCategory));
        vo.setTagsByCategory(byCategory);

        // Gift products
        List<StuGiftProduct> gifts = giftProductMapper.selectList(
                new LambdaQueryWrapper<StuGiftProduct>()
                        .eq(StuGiftProduct::getStudentId, id)
                        .eq(StuGiftProduct::getDeleted, 0)
                        .orderByDesc(StuGiftProduct::getGiftDate));
        List<GiftProductVO> giftVOs = gifts.stream().map(g -> {
            GiftProductVO gvo = new GiftProductVO();
            gvo.setId(g.getId());
            gvo.setProductName(g.getProductName());
            gvo.setGiftDate(g.getGiftDate());
            gvo.setValidUntil(g.getValidUntil());
            gvo.setStatus(g.getStatus());
            gvo.setGrantedByName(empNameMap.getOrDefault(g.getGrantedBy(), ""));
            gvo.setRemark(g.getRemark());
            return gvo;
        }).collect(Collectors.toList());
        vo.setGiftProducts(giftVOs);

        // Permission level
        vo.setPermissionLevel(level.name());

        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createStudent(StudentCreateDTO dto) {
        StuStudent student = new StuStudent();
        // Basic fields
        student.setName(dto.getName());
        student.setWechatNickname(dto.getWechatNickname());
        student.setPhone(dto.getPhone());
        student.setWechatId(dto.getWechatId());
        student.setExternalCustomerId(dto.getExternalCustomerId());
        student.setCity(dto.getCity());
        student.setAgeRange(dto.getAgeRange());
        student.setSourceChannel(dto.getSourceChannel());
        student.setGender(dto.getGender());
        student.setAge(dto.getAge());
        student.setBirthday(dto.getBirthday());
        student.setOccupation(dto.getOccupation());
        student.setMaritalStatus(dto.getMaritalStatus());
        student.setIsRetired(dto.getIsRetired());
        student.setFreeTimeSlots(dto.getFreeTimeSlots());
        student.setMemberDockingDate(dto.getMemberDockingDate());
        student.setInitialOverview(dto.getInitialOverview());
        // Attribution
        student.setCurrentStage(dto.getCurrentStage());
        student.setCurrentTeamId(dto.getCurrentTeamId());
        student.setCurrentOwnerId(dto.getCurrentOwnerId());
        student.setTrainingCampPeriod(dto.getTrainingCampPeriod());
        student.setUserStatus(dto.getUserStatus());
        student.setIntentLevel(dto.getIntentLevel());
        student.setDealStatus(dto.getDealStatus() != null ? dto.getDealStatus() : "none");
        student.setRiskStatus(dto.getRiskStatus() != null ? dto.getRiskStatus() : "normal");
        student.setAssignmentStatus(dto.getCurrentOwnerId() != null ? "assigned" : "unassigned");
        student.setRemark(dto.getRemark());
        // Activity
        student.setActivityLevel(dto.getActivityLevel());
        student.setServiceParticipation(dto.getServiceParticipation());
        student.setClassIntegration(dto.getClassIntegration());
        student.setCurrentSatisfaction(dto.getCurrentSatisfaction());
        student.setBestPoint(dto.getBestPoint());
        student.setWorstPoint(dto.getWorstPoint());
        student.setTeacherTrust(dto.getTeacherTrust());
        student.setClassTeacherTrust(dto.getClassTeacherTrust());
        student.setCommunityBelonging(dto.getCommunityBelonging());
        student.setWillingToShare(dto.getWillingToShare());
        student.setSpreadWillingness(dto.getSpreadWillingness());
        student.setEmotionalValueNeed(dto.getEmotionalValueNeed());
        student.setCompanionshipNeed(dto.getCompanionshipNeed());
        // Payment
        student.setPaymentAbility(dto.getPaymentAbility());
        student.setNeedFocusFollowup(dto.getNeedFocusFollowup());
        student.setHistoricalConsumption(dto.getHistoricalConsumption());
        student.setPriceSensitivity(dto.getPriceSensitivity());
        student.setHighTicketAcceptance(dto.getHighTicketAcceptance());
        student.setSuitableAsCase(dto.getSuitableAsCase());
        student.setInterestedMemberBenefit(dto.getInterestedMemberBenefit());
        student.setEnrollmentDate(LocalDate.now());

        // Resolve supervisor from owner's team relationship
        if (dto.getCurrentOwnerId() != null) {
            resolveSupervisor(student, dto.getCurrentOwnerId());
        }

        // Generate studentNo
        student.setStudentNo(generateStudentNo());

        save(student);

        // Write owner_history if owner assigned
        if (dto.getCurrentOwnerId() != null) {
            StuOwnerHistory oh = new StuOwnerHistory();
            oh.setStudentId(student.getId());
            oh.setOwnerId(dto.getCurrentOwnerId());
            oh.setSupervisorId(student.getCurrentSupervisorId());
            oh.setTeamId(dto.getCurrentTeamId());
            oh.setStage(dto.getCurrentStage());
            oh.setStartedAt(LocalDateTime.now());
            oh.setSourceType("initial");
            oh.setOperatorId(StpUtil.getLoginIdAsLong());
            ownerHistoryMapper.insert(oh);
        }

        // Write stage_history
        StuStageHistory sh = new StuStageHistory();
        sh.setStudentId(student.getId());
        sh.setStage(dto.getCurrentStage());
        sh.setTeamId(dto.getCurrentTeamId());
        sh.setOwnerId(dto.getCurrentOwnerId());
        sh.setPeriod(dto.getTrainingCampPeriod());
        sh.setStartedAt(LocalDateTime.now());
        sh.setSourceType("initial");
        stageHistoryMapper.insert(sh);

        // Write lifecycle event
        StuLifecycleEvent event = new StuLifecycleEvent();
        event.setStudentId(student.getId());
        event.setEventType("import");
        event.setEventName("学员新增");
        event.setEventTime(LocalDateTime.now());
        event.setOperatorId(StpUtil.getLoginIdAsLong());
        lifecycleEventMapper.insert(event);

        return student.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStudent(Long id, StudentUpdateDTO dto) {
        StuStudent student = getById(id);
        if (student == null || student.getDeleted() == 1) {
            throw BusinessException.param("学员不存在");
        }

        StuStudent update = new StuStudent();
        update.setId(id);

        if (dto.getName() != null) update.setName(dto.getName());
        if (dto.getWechatNickname() != null) update.setWechatNickname(dto.getWechatNickname());
        if (dto.getPhone() != null) update.setPhone(dto.getPhone());
        if (dto.getWechatId() != null) update.setWechatId(dto.getWechatId());
        if (dto.getExternalCustomerId() != null) update.setExternalCustomerId(dto.getExternalCustomerId());
        if (dto.getCity() != null) update.setCity(dto.getCity());
        if (dto.getAgeRange() != null) update.setAgeRange(dto.getAgeRange());
        if (dto.getSourceChannel() != null) update.setSourceChannel(dto.getSourceChannel());
        if (dto.getGender() != null) update.setGender(dto.getGender());
        if (dto.getAge() != null) update.setAge(dto.getAge());
        if (dto.getBirthday() != null) update.setBirthday(dto.getBirthday());
        if (dto.getOccupation() != null) update.setOccupation(dto.getOccupation());
        if (dto.getMaritalStatus() != null) update.setMaritalStatus(dto.getMaritalStatus());
        if (dto.getIsRetired() != null) update.setIsRetired(dto.getIsRetired());
        if (dto.getFreeTimeSlots() != null) update.setFreeTimeSlots(dto.getFreeTimeSlots());
        if (dto.getMemberDockingDate() != null) update.setMemberDockingDate(dto.getMemberDockingDate());
        if (dto.getInitialOverview() != null) update.setInitialOverview(dto.getInitialOverview());
        if (dto.getUserStatus() != null) update.setUserStatus(dto.getUserStatus());
        if (dto.getIntentLevel() != null) update.setIntentLevel(dto.getIntentLevel());
        if (dto.getDealStatus() != null) update.setDealStatus(dto.getDealStatus());
        if (dto.getRiskStatus() != null) update.setRiskStatus(dto.getRiskStatus());
        if (dto.getRemark() != null) update.setRemark(dto.getRemark());
        if (dto.getActivityLevel() != null) update.setActivityLevel(dto.getActivityLevel());
        if (dto.getServiceParticipation() != null) update.setServiceParticipation(dto.getServiceParticipation());
        if (dto.getClassIntegration() != null) update.setClassIntegration(dto.getClassIntegration());
        if (dto.getCurrentSatisfaction() != null) update.setCurrentSatisfaction(dto.getCurrentSatisfaction());
        if (dto.getBestPoint() != null) update.setBestPoint(dto.getBestPoint());
        if (dto.getWorstPoint() != null) update.setWorstPoint(dto.getWorstPoint());
        if (dto.getTeacherTrust() != null) update.setTeacherTrust(dto.getTeacherTrust());
        if (dto.getClassTeacherTrust() != null) update.setClassTeacherTrust(dto.getClassTeacherTrust());
        if (dto.getCommunityBelonging() != null) update.setCommunityBelonging(dto.getCommunityBelonging());
        if (dto.getWillingToShare() != null) update.setWillingToShare(dto.getWillingToShare());
        if (dto.getSpreadWillingness() != null) update.setSpreadWillingness(dto.getSpreadWillingness());
        if (dto.getEmotionalValueNeed() != null) update.setEmotionalValueNeed(dto.getEmotionalValueNeed());
        if (dto.getCompanionshipNeed() != null) update.setCompanionshipNeed(dto.getCompanionshipNeed());
        if (dto.getPaymentAbility() != null) update.setPaymentAbility(dto.getPaymentAbility());
        if (dto.getNeedFocusFollowup() != null) update.setNeedFocusFollowup(dto.getNeedFocusFollowup());
        if (dto.getHistoricalConsumption() != null) update.setHistoricalConsumption(dto.getHistoricalConsumption());
        if (dto.getPriceSensitivity() != null) update.setPriceSensitivity(dto.getPriceSensitivity());
        if (dto.getHighTicketAcceptance() != null) update.setHighTicketAcceptance(dto.getHighTicketAcceptance());
        if (dto.getSuitableAsCase() != null) update.setSuitableAsCase(dto.getSuitableAsCase());
        if (dto.getInterestedMemberBenefit() != null) update.setInterestedMemberBenefit(dto.getInterestedMemberBenefit());

        updateById(update);
    }

    public void deleteStudent(Long id) {
        StuStudent student = getById(id);
        if (student == null || student.getDeleted() == 1) {
            throw BusinessException.param("学员不存在");
        }
        removeById(id); // Logical delete via @TableLogic
    }

    public StudentGrowthVO getGrowth(Long id) {
        StuStudent s = getById(id);
        if (s == null || s.getDeleted() == 1) {
            throw BusinessException.param("学员不存在");
        }

        StudentGrowthVO vo = new StudentGrowthVO();

        // Learning days: from current stage history started_at
        List<StuStageHistory> stageHistories = stageHistoryMapper.selectList(
                new LambdaQueryWrapper<StuStageHistory>()
                        .eq(StuStageHistory::getStudentId, id)
                        .isNull(StuStageHistory::getEndedAt)
                        .orderByDesc(StuStageHistory::getStartedAt));
        if (!stageHistories.isEmpty()) {
            long days = ChronoUnit.DAYS.between(stageHistories.get(0).getStartedAt(), LocalDateTime.now());
            vo.setLearningDays((int) days);
        } else {
            vo.setLearningDays(0);
        }

        vo.setCurrentUserStatus(s.getUserStatus());
        vo.setCurrentRiskStatus(s.getRiskStatus());

        // Last interaction: from service records
        List<StuServiceRecord> records = serviceRecordMapper.selectList(
                new LambdaQueryWrapper<StuServiceRecord>()
                        .eq(StuServiceRecord::getStudentId, id)
                        .eq(StuServiceRecord::getDeleted, 0)
                        .orderByDesc(StuServiceRecord::getCreatedAt)
                        .last("LIMIT 1"));
        if (!records.isEmpty()) {
            long hoursAgo = ChronoUnit.HOURS.between(records.get(0).getCreatedAt(), LocalDateTime.now());
            if (hoursAgo < 1) vo.setLastInteractionTime("刚刚");
            else if (hoursAgo < 24) vo.setLastInteractionTime(hoursAgo + " 小时前");
            else vo.setLastInteractionTime((hoursAgo / 24) + " 天前");
        } else {
            vo.setLastInteractionTime("暂无");
        }

        // Current advice based on risk + user status
        vo.setCurrentAdvice(buildAdvice(s.getRiskStatus(), s.getUserStatus()));

        return vo;
    }

    public List<OwnerHistoryVO> getOwnerHistory(Long studentId) {
        List<StuOwnerHistory> histories = ownerHistoryMapper.selectList(
                new LambdaQueryWrapper<StuOwnerHistory>()
                        .eq(StuOwnerHistory::getStudentId, studentId)
                        .orderByDesc(StuOwnerHistory::getStartedAt));

        Map<Long, String> empNameMap = buildEmpNameMap();
        Map<Long, String> teamNameMap = buildTeamNameMap();

        return histories.stream().map(h -> {
            OwnerHistoryVO vo = new OwnerHistoryVO();
            vo.setId(h.getId());
            vo.setStudentId(h.getStudentId());
            vo.setOwnerId(h.getOwnerId());
            vo.setOwnerName(empNameMap.getOrDefault(h.getOwnerId(), ""));
            vo.setSupervisorId(h.getSupervisorId());
            vo.setSupervisorName(empNameMap.getOrDefault(h.getSupervisorId(), ""));
            vo.setTeamId(h.getTeamId());
            vo.setTeamName(teamNameMap.getOrDefault(h.getTeamId(), ""));
            vo.setStage(h.getStage());
            vo.setStartedAt(h.getStartedAt());
            vo.setEndedAt(h.getEndedAt());
            vo.setSourceType(h.getSourceType());
            vo.setSourceRefId(h.getSourceRefId());
            vo.setOperatorId(h.getOperatorId());
            vo.setOperatorName(empNameMap.getOrDefault(h.getOperatorId(), ""));
            return vo;
        }).collect(Collectors.toList());
    }

    public List<StageHistoryVO> getStageHistory(Long studentId) {
        List<StuStageHistory> histories = stageHistoryMapper.selectList(
                new LambdaQueryWrapper<StuStageHistory>()
                        .eq(StuStageHistory::getStudentId, studentId)
                        .orderByDesc(StuStageHistory::getStartedAt));

        Map<Long, String> empNameMap = buildEmpNameMap();
        Map<Long, String> teamNameMap = buildTeamNameMap();

        return histories.stream().map(h -> {
            StageHistoryVO vo = new StageHistoryVO();
            vo.setId(h.getId());
            vo.setStudentId(h.getStudentId());
            vo.setStage(h.getStage());
            vo.setTeamId(h.getTeamId());
            vo.setTeamName(teamNameMap.getOrDefault(h.getTeamId(), ""));
            vo.setOwnerId(h.getOwnerId());
            vo.setOwnerName(empNameMap.getOrDefault(h.getOwnerId(), ""));
            vo.setPeriod(h.getPeriod());
            vo.setStartedAt(h.getStartedAt());
            vo.setEndedAt(h.getEndedAt());
            vo.setSourceType(h.getSourceType());
            return vo;
        }).collect(Collectors.toList());
    }

    public List<LifecycleEventVO> getLifecycleEvents(Long studentId) {
        List<StuLifecycleEvent> events = lifecycleEventMapper.selectList(
                new LambdaQueryWrapper<StuLifecycleEvent>()
                        .eq(StuLifecycleEvent::getStudentId, studentId)
                        .orderByDesc(StuLifecycleEvent::getEventTime));

        Map<Long, String> empNameMap = buildEmpNameMap();

        return events.stream().map(e -> {
            LifecycleEventVO vo = new LifecycleEventVO();
            vo.setId(e.getId());
            vo.setStudentId(e.getStudentId());
            vo.setEventType(e.getEventType());
            vo.setEventName(e.getEventName());
            vo.setEventTime(e.getEventTime());
            vo.setRefId(e.getRefId());
            vo.setRefType(e.getRefType());
            vo.setMetadata(e.getMetadata());
            vo.setOperatorId(e.getOperatorId());
            vo.setOperatorName(empNameMap.getOrDefault(e.getOperatorId(), ""));
            return vo;
        }).collect(Collectors.toList());
    }

    // ---- Batch Assign (Unassigned Pool) ----

    @Transactional(rollbackFor = Exception.class)
    public void batchAssign(List<Long> studentIds, Long ownerId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        Long supervisorId = findSupervisorId(ownerId);

        for (Long studentId : studentIds) {
            StuStudent student = getById(studentId);
            if (student == null || student.getDeleted() == 1) continue;
            if (!"unassigned".equals(student.getAssignmentStatus())) continue;

            StuStudent update = new StuStudent();
            update.setId(studentId);
            update.setCurrentOwnerId(ownerId);
            update.setCurrentSupervisorId(supervisorId);
            update.setAssignmentStatus("assigned");
            updateById(update);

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

    private Long findSupervisorId(Long memberId) {
        List<OrgSupervisorMember> relations = supervisorMemberMapper.selectList(
                new LambdaQueryWrapper<OrgSupervisorMember>()
                        .eq(OrgSupervisorMember::getMemberId, memberId)
                        .eq(OrgSupervisorMember::getStatus, "active")
                        .last("LIMIT 1"));
        return relations.isEmpty() ? null : relations.get(0).getSupervisorId();
    }

    // ---- Helper methods ----

    private String generateStudentNo() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "S" + datePart;
        // Count today's students for sequence
        long count = count(new LambdaQueryWrapper<StuStudent>()
                .likeRight(StuStudent::getStudentNo, prefix));
        return prefix + String.format("%05d", count + 1);
    }

    private void resolveSupervisor(StuStudent student, Long ownerId) {
        List<OrgSupervisorMember> relations = supervisorMemberMapper.selectList(
                new LambdaQueryWrapper<OrgSupervisorMember>()
                        .eq(OrgSupervisorMember::getMemberId, ownerId)
                        .eq(OrgSupervisorMember::getStatus, "active")
                        .last("LIMIT 1"));
        if (!relations.isEmpty()) {
            student.setCurrentSupervisorId(relations.get(0).getSupervisorId());
            if (student.getCurrentTeamId() == null) {
                student.setCurrentTeamId(relations.get(0).getTeamId());
            }
        }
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

    private Map<Long, List<TagBriefVO>> buildStudentTagMap(List<Long> studentIds) {
        if (studentIds.isEmpty()) return Collections.emptyMap();

        List<StuStudentTag> studentTags = studentTagMapper.selectList(
                new LambdaQueryWrapper<StuStudentTag>()
                        .in(StuStudentTag::getStudentId, studentIds));

        if (studentTags.isEmpty()) return Collections.emptyMap();

        List<Long> tagIds = studentTags.stream().map(StuStudentTag::getTagId).distinct().collect(Collectors.toList());
        List<StuTag> tags = tagMapper.selectBatchIds(tagIds);
        Map<Long, StuTag> tagMap = tags.stream().collect(Collectors.toMap(StuTag::getId, t -> t));

        Map<String, String> sourceTypeMap = studentTags.stream()
                .collect(Collectors.toMap(
                        st -> st.getStudentId() + "_" + st.getTagId(),
                        st -> st.getSourceType() != null ? st.getSourceType() : "manual",
                        (a, b) -> a));

        return studentTags.stream()
                .filter(st -> tagMap.containsKey(st.getTagId()))
                .collect(Collectors.groupingBy(
                        StuStudentTag::getStudentId,
                        Collectors.mapping(st -> {
                            StuTag tag = tagMap.get(st.getTagId());
                            TagBriefVO vo = new TagBriefVO();
                            vo.setId(tag.getId());
                            vo.setTagName(tag.getTagName());
                            vo.setTagColor(tag.getTagColor());
                            vo.setTagCategory(tag.getTagCategory());
                            vo.setSourceType(sourceTypeMap.getOrDefault(st.getStudentId() + "_" + st.getTagId(), "manual"));
                            return vo;
                        }, Collectors.toList())));
    }

    private String buildAdvice(String riskStatus, String userStatus) {
        if ("high_risk".equals(riskStatus) || "lost".equals(riskStatus)) return "急需关注，建议立即主动联系";
        if ("attention".equals(riskStatus)) return "需要加强互动和关注";
        if ("hesitating".equals(userStatus) || "starting_silent".equals(userStatus)) return "加强鼓励和作品反馈";
        if ("high_intent".equals(userStatus) || "starting_consult".equals(userStatus)) return "抓住意向窗口，及时跟进";
        if ("stable_learning".equals(userStatus)) return "保持当前节奏，定期互动";
        if ("high_engagement".equals(userStatus)) return "维持活跃度，引导深度转化";
        return "保持关注";
    }
}
