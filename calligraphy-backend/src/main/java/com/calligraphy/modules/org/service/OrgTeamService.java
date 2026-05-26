package com.calligraphy.modules.org.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.org.dto.TeamCreateDTO;
import com.calligraphy.modules.org.dto.TeamUpdateDTO;
import com.calligraphy.modules.org.entity.OrgSupervisorMember;
import com.calligraphy.modules.org.entity.OrgTeam;
import com.calligraphy.modules.org.mapper.OrgSupervisorMemberMapper;
import com.calligraphy.modules.org.mapper.OrgTeamMapper;
import com.calligraphy.modules.org.vo.TeamVO;
import com.calligraphy.modules.student.entity.StuStudent;
import com.calligraphy.modules.student.mapper.StuStudentMapper;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrgTeamService extends ServiceImpl<OrgTeamMapper, OrgTeam> {

    private final OrgSupervisorMemberMapper supervisorMemberMapper;
    private final SysEmployeeMapper employeeMapper;
    private final StuStudentMapper studentMapper;

    public List<TeamVO> listWithStats() {
        List<OrgTeam> teams = list(new LambdaQueryWrapper<OrgTeam>()
                .eq(OrgTeam::getDeleted, 0)
                .orderByAsc(OrgTeam::getSortOrder));

        // Build employee name map
        List<SysEmployee> allEmployees = employeeMapper.selectList(
                new LambdaQueryWrapper<SysEmployee>().eq(SysEmployee::getDeleted, 0));
        Map<Long, String> empNameMap = allEmployees.stream()
                .collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName, (a, b) -> a));

        // Build team member count map from org_supervisor_member
        List<OrgSupervisorMember> activeRelations = supervisorMemberMapper.selectList(
                new LambdaQueryWrapper<OrgSupervisorMember>().eq(OrgSupervisorMember::getStatus, "active"));

        // Count teachers per team
        Map<Long, Long> teacherCountMap = activeRelations.stream()
                .collect(Collectors.groupingBy(OrgSupervisorMember::getTeamId, Collectors.counting()));

        // Find supervisor names per team (supervisor = the supervisor_id in active relations)
        Map<Long, List<Long>> teamSupervisorMap = activeRelations.stream()
                .collect(Collectors.groupingBy(OrgSupervisorMember::getTeamId,
                        Collectors.mapping(OrgSupervisorMember::getSupervisorId, Collectors.toList())));
        Map<Long, String> teamSupervisorNameMap = teamSupervisorMap.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().stream().distinct()
                                .map(id -> empNameMap.getOrDefault(id, ""))
                                .filter(n -> !n.isEmpty())
                                .collect(Collectors.joining(", "))
                ));

        return teams.stream().map(team -> {
            TeamVO vo = new TeamVO();
            vo.setId(team.getId());
            vo.setTeamCode(team.getTeamCode());
            vo.setTeamName(team.getTeamName());
            vo.setTeamType(team.getTeamType());
            vo.setDescription(team.getDescription());
            vo.setSortOrder(team.getSortOrder());
            vo.setStatus(team.getStatus());
            vo.setSupervisorName(teamSupervisorNameMap.getOrDefault(team.getId(), ""));
            vo.setTeacherCount(teacherCountMap.getOrDefault(team.getId(), 0L).intValue());
            // Real student counts from stu_student
            Long studentCount = studentMapper.selectCount(new LambdaQueryWrapper<StuStudent>()
                    .eq(StuStudent::getCurrentTeamId, team.getId())
                    .eq(StuStudent::getDeleted, 0));
            vo.setStudentCount(studentCount.intValue());
            LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
            Long monthNewCount = studentMapper.selectCount(new LambdaQueryWrapper<StuStudent>()
                    .eq(StuStudent::getCurrentTeamId, team.getId())
                    .eq(StuStudent::getDeleted, 0)
                    .ge(StuStudent::getCreatedAt, monthStart));
            vo.setMonthNewCount(monthNewCount.intValue());
            vo.setCreatedAt(team.getCreatedAt());
            vo.setUpdatedAt(team.getUpdatedAt());
            return vo;
        }).collect(Collectors.toList());
    }

    public TeamVO getDetail(Long id) {
        OrgTeam team = getById(id);
        if (team == null || team.getDeleted() == 1) {
            throw BusinessException.param("团队不存在");
        }
        List<TeamVO> list = listWithStats();
        return list.stream()
                .filter(vo -> vo.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> BusinessException.param("团队不存在"));
    }

    public void createTeam(TeamCreateDTO dto) {
        // Check teamCode uniqueness
        OrgTeam existing = getOne(new LambdaQueryWrapper<OrgTeam>()
                .eq(OrgTeam::getTeamCode, dto.getTeamCode())
                .eq(OrgTeam::getDeleted, 0));
        if (existing != null) {
            throw BusinessException.param("团队编码已存在");
        }

        OrgTeam team = new OrgTeam();
        team.setTeamCode(dto.getTeamCode());
        team.setTeamName(dto.getTeamName());
        team.setTeamType(dto.getTeamType());
        team.setDescription(dto.getDescription());
        team.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        team.setStatus(1);
        save(team);
    }

    public void updateTeam(Long id, TeamUpdateDTO dto) {
        OrgTeam team = getById(id);
        if (team == null || team.getDeleted() == 1) {
            throw BusinessException.param("团队不存在");
        }

        OrgTeam update = new OrgTeam();
        update.setId(id);
        if (dto.getTeamName() != null) update.setTeamName(dto.getTeamName());
        if (dto.getTeamType() != null) update.setTeamType(dto.getTeamType());
        if (dto.getDescription() != null) update.setDescription(dto.getDescription());
        if (dto.getSortOrder() != null) update.setSortOrder(dto.getSortOrder());
        if (dto.getStatus() != null) update.setStatus(dto.getStatus());
        updateById(update);
    }

    public List<SysEmployee> getTeamMembers(Long teamId) {
        OrgTeam team = getById(teamId);
        if (team == null || team.getDeleted() == 1) {
            throw BusinessException.param("团队不存在");
        }
        // Find active members in this team via org_supervisor_member
        List<OrgSupervisorMember> relations = supervisorMemberMapper.selectList(
                new LambdaQueryWrapper<OrgSupervisorMember>()
                        .eq(OrgSupervisorMember::getTeamId, teamId)
                        .eq(OrgSupervisorMember::getStatus, "active"));

        if (relations.isEmpty()) return new ArrayList<>();

        List<Long> memberIds = relations.stream()
                .map(OrgSupervisorMember::getMemberId)
                .distinct()
                .collect(Collectors.toList());

        return employeeMapper.selectBatchIds(memberIds);
    }
}
