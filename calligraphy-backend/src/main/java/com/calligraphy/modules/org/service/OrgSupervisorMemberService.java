package com.calligraphy.modules.org.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.org.dto.SupervisorAssignDTO;
import com.calligraphy.modules.org.dto.SupervisorChangeDTO;
import com.calligraphy.modules.org.entity.OrgSupervisorMember;
import com.calligraphy.modules.org.entity.OrgSupervisorMemberHistory;
import com.calligraphy.modules.org.entity.OrgTeam;
import com.calligraphy.modules.org.mapper.OrgSupervisorMemberHistoryMapper;
import com.calligraphy.modules.org.mapper.OrgSupervisorMemberMapper;
import com.calligraphy.modules.org.mapper.OrgTeamMapper;
import com.calligraphy.modules.student.entity.StuStudent;
import com.calligraphy.modules.student.mapper.StuStudentMapper;
import com.calligraphy.modules.org.vo.SupervisorHistoryVO;
import com.calligraphy.modules.org.vo.SupervisorRelationVO;
import com.calligraphy.modules.org.vo.SupervisorTreeVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrgSupervisorMemberService extends ServiceImpl<OrgSupervisorMemberMapper, OrgSupervisorMember> {

    private final OrgSupervisorMemberHistoryMapper historyMapper;
    private final OrgTeamMapper teamMapper;
    private final SysEmployeeMapper employeeMapper;
    private final StuStudentMapper studentMapper;

    public List<SupervisorTreeVO> getTree() {
        // Get all teams
        List<OrgTeam> teams = teamMapper.selectList(new LambdaQueryWrapper<OrgTeam>()
                .eq(OrgTeam::getDeleted, 0)
                .orderByAsc(OrgTeam::getSortOrder));

        // Get all active relations
        List<OrgSupervisorMember> activeRelations = list(new LambdaQueryWrapper<OrgSupervisorMember>()
                .eq(OrgSupervisorMember::getStatus, "active"));

        // Build employee map
        Set<Long> empIds = new HashSet<>();
        activeRelations.forEach(r -> { empIds.add(r.getSupervisorId()); empIds.add(r.getMemberId()); });
        Map<Long, SysEmployee> empMap = new HashMap<>();
        if (!empIds.isEmpty()) {
            employeeMapper.selectBatchIds(empIds).forEach(e -> empMap.put(e.getId(), e));
        }

        // Group by team, then by supervisor
        Map<Long, List<OrgSupervisorMember>> byTeam = activeRelations.stream()
                .collect(Collectors.groupingBy(OrgSupervisorMember::getTeamId));

        return teams.stream().map(team -> {
            SupervisorTreeVO treeVO = new SupervisorTreeVO();
            treeVO.setTeamId(team.getId());
            treeVO.setTeamName(team.getTeamName());
            treeVO.setTeamType(team.getTeamType());

            List<OrgSupervisorMember> teamRelations = byTeam.getOrDefault(team.getId(), Collections.emptyList());
            Map<Long, List<OrgSupervisorMember>> bySupervisor = teamRelations.stream()
                    .collect(Collectors.groupingBy(OrgSupervisorMember::getSupervisorId));

            List<SupervisorTreeVO.SupervisorNode> supervisorNodes = bySupervisor.entrySet().stream()
                    .map(entry -> {
                        SupervisorTreeVO.SupervisorNode node = new SupervisorTreeVO.SupervisorNode();
                        node.setSupervisorId(entry.getKey());
                        SysEmployee sup = empMap.get(entry.getKey());
                        node.setSupervisorName(sup != null ? sup.getRealName() : "");
                        node.setSupervisorCode(sup != null ? sup.getUsername() : "");

                        List<SupervisorTreeVO.MemberNode> members = entry.getValue().stream()
                                .map(rel -> {
                                    SupervisorTreeVO.MemberNode memberNode = new SupervisorTreeVO.MemberNode();
                                    memberNode.setMemberId(rel.getMemberId());
                                    SysEmployee mem = empMap.get(rel.getMemberId());
                                    memberNode.setMemberName(mem != null ? mem.getRealName() : "");
                                    memberNode.setMemberCode(mem != null ? mem.getUsername() : "");
                                    memberNode.setStartedAt(rel.getStartedAt());
                                    long count = studentMapper.selectCount(
                                            new LambdaQueryWrapper<StuStudent>().eq(StuStudent::getCurrentOwnerId, rel.getMemberId()));
                                    memberNode.setStudentCount((int) count);
                                    return memberNode;
                                }).collect(Collectors.toList());
                        node.setMembers(members);
                        return node;
                    }).collect(Collectors.toList());

            treeVO.setSupervisors(supervisorNodes);
            return treeVO;
        }).collect(Collectors.toList());
    }

    public List<SupervisorRelationVO> getRelationList(String status) {
        LambdaQueryWrapper<OrgSupervisorMember> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isEmpty()) {
            wrapper.eq(OrgSupervisorMember::getStatus, status);
        }
        wrapper.orderByDesc(OrgSupervisorMember::getStatus)
               .orderByDesc(OrgSupervisorMember::getCreatedAt);

        List<OrgSupervisorMember> relations = list(wrapper);

        // Build maps
        Set<Long> empIds = new HashSet<>();
        relations.forEach(r -> { empIds.add(r.getSupervisorId()); empIds.add(r.getMemberId()); });
        Map<Long, SysEmployee> empMap = new HashMap<>();
        if (!empIds.isEmpty()) {
            employeeMapper.selectBatchIds(empIds).forEach(e -> empMap.put(e.getId(), e));
        }

        Set<Long> teamIds = relations.stream().map(OrgSupervisorMember::getTeamId).collect(Collectors.toSet());
        Map<Long, OrgTeam> teamMap = new HashMap<>();
        if (!teamIds.isEmpty()) {
            teamMapper.selectBatchIds(teamIds).forEach(t -> teamMap.put(t.getId(), t));
        }

        return relations.stream().map(rel -> {
            SupervisorRelationVO vo = new SupervisorRelationVO();
            vo.setId(rel.getId());
            vo.setSupervisorId(rel.getSupervisorId());
            vo.setSupervisorName(empMap.containsKey(rel.getSupervisorId())
                    ? empMap.get(rel.getSupervisorId()).getRealName() : "");
            vo.setMemberId(rel.getMemberId());
            vo.setMemberName(empMap.containsKey(rel.getMemberId())
                    ? empMap.get(rel.getMemberId()).getRealName() : "");
            vo.setTeamId(rel.getTeamId());
            vo.setTeamName(teamMap.containsKey(rel.getTeamId())
                    ? teamMap.get(rel.getTeamId()).getTeamName() : "");
            vo.setStartedAt(rel.getStartedAt());
            vo.setStatus(rel.getStatus());
            return vo;
        }).collect(Collectors.toList());
    }

    public List<SupervisorHistoryVO> getHistory() {
        List<OrgSupervisorMemberHistory> histories = historyMapper.selectList(
                new LambdaQueryWrapper<OrgSupervisorMemberHistory>()
                        .orderByDesc(OrgSupervisorMemberHistory::getCreatedAt));

        // Build maps
        Set<Long> empIds = new HashSet<>();
        histories.forEach(h -> {
            empIds.add(h.getSupervisorId());
            empIds.add(h.getMemberId());
            if (h.getOperatorId() != null) empIds.add(h.getOperatorId());
        });
        Map<Long, SysEmployee> empMap = new HashMap<>();
        if (!empIds.isEmpty()) {
            employeeMapper.selectBatchIds(empIds).forEach(e -> empMap.put(e.getId(), e));
        }

        Set<Long> teamIds = histories.stream().map(OrgSupervisorMemberHistory::getTeamId).collect(Collectors.toSet());
        Map<Long, OrgTeam> teamMap = new HashMap<>();
        if (!teamIds.isEmpty()) {
            teamMapper.selectBatchIds(teamIds).forEach(t -> teamMap.put(t.getId(), t));
        }

        return histories.stream().map(h -> {
            SupervisorHistoryVO vo = new SupervisorHistoryVO();
            vo.setId(h.getId());
            vo.setSupervisorId(h.getSupervisorId());
            vo.setSupervisorName(empMap.containsKey(h.getSupervisorId())
                    ? empMap.get(h.getSupervisorId()).getRealName() : "");
            vo.setMemberId(h.getMemberId());
            vo.setMemberName(empMap.containsKey(h.getMemberId())
                    ? empMap.get(h.getMemberId()).getRealName() : "");
            vo.setTeamId(h.getTeamId());
            vo.setTeamName(teamMap.containsKey(h.getTeamId())
                    ? teamMap.get(h.getTeamId()).getTeamName() : "");
            vo.setStartedAt(h.getStartedAt());
            vo.setEndedAt(h.getEndedAt());
            vo.setChangeReason(h.getChangeReason());
            vo.setOperatorId(h.getOperatorId());
            vo.setOperatorName(h.getOperatorId() != null && empMap.containsKey(h.getOperatorId())
                    ? empMap.get(h.getOperatorId()).getRealName() : "");
            vo.setCreatedAt(h.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public void assignSupervisor(SupervisorAssignDTO dto) {
        // Check if member already has an active supervisor
        OrgSupervisorMember existing = findActiveByMember(dto.getMemberId());
        if (existing != null) {
            throw BusinessException.param("该成员已有活跃主管关系，请使用变更主管功能");
        }

        // Validate supervisor and member exist
        validateEmployeeExists(dto.getSupervisorId(), "主管");
        validateEmployeeExists(dto.getMemberId(), "成员");

        LocalDateTime now = LocalDateTime.now();

        // Create new active record
        OrgSupervisorMember relation = new OrgSupervisorMember();
        relation.setSupervisorId(dto.getSupervisorId());
        relation.setMemberId(dto.getMemberId());
        relation.setTeamId(dto.getTeamId());
        relation.setStartedAt(now);
        relation.setStatus("active");
        relation.setCreatedAt(now);
        save(relation);

        // Write history
        OrgSupervisorMemberHistory history = new OrgSupervisorMemberHistory();
        history.setSupervisorId(dto.getSupervisorId());
        history.setMemberId(dto.getMemberId());
        history.setTeamId(dto.getTeamId());
        history.setStartedAt(now);
        history.setChangeReason(dto.getReason() != null ? dto.getReason() : "初始分配");
        history.setOperatorId(StpUtil.getLoginIdAsLong());
        history.setCreatedAt(now);
        historyMapper.insert(history);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeSupervisor(SupervisorChangeDTO dto) {
        validateEmployeeExists(dto.getNewSupervisorId(), "新主管");

        OrgSupervisorMember old = findActiveByMember(dto.getMemberId());
        if (old == null) {
            throw BusinessException.param("该成员没有活跃主管关系，请使用分配主管功能");
        }

        if (old.getSupervisorId().equals(dto.getNewSupervisorId())) {
            throw BusinessException.param("新主管与当前主管相同");
        }

        LocalDateTime now = LocalDateTime.now();
        String oldSupervisorName = getEmployeeName(old.getSupervisorId());
        String newSupervisorName = getEmployeeName(dto.getNewSupervisorId());

        // 1. Close old record
        old.setStatus("inactive");
        old.setCreatedAt(now); // touch updatedAt - actually table has no updated_at
        updateById(old);

        // 2. Write history
        OrgSupervisorMemberHistory history = new OrgSupervisorMemberHistory();
        history.setSupervisorId(old.getSupervisorId());
        history.setMemberId(old.getMemberId());
        history.setTeamId(old.getTeamId());
        history.setStartedAt(old.getStartedAt());
        history.setEndedAt(now);
        history.setChangeReason(dto.getReason());
        history.setOperatorId(StpUtil.getLoginIdAsLong());
        history.setCreatedAt(now);
        historyMapper.insert(history);

        // 3. Determine teamId for new supervisor
        Long newTeamId = getTeamIdBySupervisor(dto.getNewSupervisorId());
        if (newTeamId == null) {
            newTeamId = old.getTeamId(); // fallback
        }

        // 4. Create new active record
        OrgSupervisorMember newRel = new OrgSupervisorMember();
        newRel.setSupervisorId(dto.getNewSupervisorId());
        newRel.setMemberId(dto.getMemberId());
        newRel.setTeamId(newTeamId);
        newRel.setStartedAt(now);
        newRel.setStatus("active");
        newRel.setCreatedAt(now);
        save(newRel);

        // 5. Sync student supervisor
        studentMapper.updateSupervisorByOwner(dto.getMemberId(), dto.getNewSupervisorId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void closeRelation(Long id) {
        OrgSupervisorMember relation = getById(id);
        if (relation == null || "inactive".equals(relation.getStatus())) {
            throw BusinessException.param("关系不存在或已关闭");
        }

        LocalDateTime now = LocalDateTime.now();

        // Close record
        relation.setStatus("inactive");
        updateById(relation);

        // Write history
        OrgSupervisorMemberHistory history = new OrgSupervisorMemberHistory();
        history.setSupervisorId(relation.getSupervisorId());
        history.setMemberId(relation.getMemberId());
        history.setTeamId(relation.getTeamId());
        history.setStartedAt(relation.getStartedAt());
        history.setEndedAt(now);
        history.setChangeReason("手动关闭");
        history.setOperatorId(StpUtil.getLoginIdAsLong());
        history.setCreatedAt(now);
        historyMapper.insert(history);
    }

    public OrgSupervisorMember findActiveByMember(Long memberId) {
        return getOne(new LambdaQueryWrapper<OrgSupervisorMember>()
                .eq(OrgSupervisorMember::getMemberId, memberId)
                .eq(OrgSupervisorMember::getStatus, "active"));
    }

    private Long getTeamIdBySupervisor(Long supervisorId) {
        // A supervisor's team is determined by their active supervisor_member record
        // or by their sys_employee.team_id
        SysEmployee emp = employeeMapper.selectById(supervisorId);
        return emp != null ? emp.getTeamId() : null;
    }

    private void validateEmployeeExists(Long employeeId, String label) {
        SysEmployee emp = employeeMapper.selectById(employeeId);
        if (emp == null) {
            throw BusinessException.param(label + "不存在");
        }
    }

    private String getEmployeeName(Long employeeId) {
        SysEmployee emp = employeeMapper.selectById(employeeId);
        return emp != null ? emp.getRealName() : "";
    }
}
