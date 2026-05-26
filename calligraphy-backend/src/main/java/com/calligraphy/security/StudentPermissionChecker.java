package com.calligraphy.security;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.org.entity.OrgEmployeeDataGrant;
import com.calligraphy.modules.org.entity.OrgSupervisorMember;
import com.calligraphy.modules.org.mapper.OrgEmployeeDataGrantMapper;
import com.calligraphy.modules.org.mapper.OrgSupervisorMemberMapper;
import com.calligraphy.modules.student.entity.StuOwnerHistory;
import com.calligraphy.modules.student.entity.StuStudent;
import com.calligraphy.modules.student.mapper.StuOwnerHistoryMapper;
import com.calligraphy.modules.student.mapper.StuStudentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class StudentPermissionChecker {

    private final StuStudentMapper studentMapper;
    private final StuOwnerHistoryMapper ownerHistoryMapper;
    private final OrgSupervisorMemberMapper supervisorMemberMapper;
    private final OrgEmployeeDataGrantMapper dataGrantMapper;

    public enum PermissionLevel {
        FULL,       // Read + write
        READ_ONLY,  // Limited read-only (history/granted)
        DENY
    }

    public PermissionLevel canView(Long userId, Long studentId) {
        if (isAdmin(userId)) return PermissionLevel.FULL;

        StuStudent s = studentMapper.selectById(studentId);
        if (s == null) return PermissionLevel.DENY;

        // Current owner
        if (s.getCurrentOwnerId() != null && s.getCurrentOwnerId().equals(userId)) return PermissionLevel.FULL;

        // Current supervisor
        if (s.getCurrentSupervisorId() != null && s.getCurrentSupervisorId().equals(userId)) return PermissionLevel.FULL;

        // Supervisor of current owner
        if (s.getCurrentOwnerId() != null && isSupervisorOf(userId, s.getCurrentOwnerId())) return PermissionLevel.FULL;

        // Historical owner (read-only)
        if (hasOwnerHistory(userId, studentId)) return PermissionLevel.READ_ONLY;

        // Data grant
        if (hasGrant(userId, studentId, s.getCurrentTeamId())) return PermissionLevel.READ_ONLY;

        return PermissionLevel.DENY;
    }

    public PermissionLevel canEdit(Long userId, Long studentId) {
        if (isAdmin(userId)) return PermissionLevel.FULL;

        StuStudent s = studentMapper.selectById(studentId);
        if (s == null) return PermissionLevel.DENY;

        // Current owner
        if (s.getCurrentOwnerId() != null && s.getCurrentOwnerId().equals(userId)) return PermissionLevel.FULL;

        // Supervisor with student:update_team permission
        if (s.getCurrentSupervisorId() != null && s.getCurrentSupervisorId().equals(userId)
                && StpUtil.hasPermission("student:update_team")) return PermissionLevel.FULL;

        // Supervisor of current owner with permission
        if (s.getCurrentOwnerId() != null && isSupervisorOf(userId, s.getCurrentOwnerId())
                && StpUtil.hasPermission("student:update_team")) return PermissionLevel.FULL;

        return PermissionLevel.DENY;
    }

    public void assertCanView(Long userId, Long studentId) {
        if (canView(userId, studentId) == PermissionLevel.DENY) {
            throw BusinessException.perm("无权查看该学员");
        }
    }

    public void assertCanEdit(Long userId, Long studentId) {
        if (canEdit(userId, studentId) == PermissionLevel.DENY) {
            throw BusinessException.perm("无权编辑该学员");
        }
    }

    private boolean isAdmin(Long userId) {
        try {
            return StpUtil.getRoleList().contains("admin");
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isSupervisorOf(Long supervisorId, Long memberId) {
        List<OrgSupervisorMember> relations = supervisorMemberMapper.selectList(
                new LambdaQueryWrapper<OrgSupervisorMember>()
                        .eq(OrgSupervisorMember::getSupervisorId, supervisorId)
                        .eq(OrgSupervisorMember::getMemberId, memberId)
                        .eq(OrgSupervisorMember::getStatus, "active"));
        return !relations.isEmpty();
    }

    private boolean hasOwnerHistory(Long userId, Long studentId) {
        List<StuOwnerHistory> histories = ownerHistoryMapper.selectList(
                new LambdaQueryWrapper<StuOwnerHistory>()
                        .eq(StuOwnerHistory::getOwnerId, userId)
                        .eq(StuOwnerHistory::getStudentId, studentId));
        return !histories.isEmpty();
    }

    private boolean hasGrant(Long userId, Long studentId, Long teamId) {
        // Check student-level grant
        List<OrgEmployeeDataGrant> studentGrants = dataGrantMapper.selectList(
                new LambdaQueryWrapper<OrgEmployeeDataGrant>()
                        .eq(OrgEmployeeDataGrant::getGranteeEmployeeId, userId)
                        .eq(OrgEmployeeDataGrant::getTargetType, "student")
                        .eq(OrgEmployeeDataGrant::getTargetId, studentId)
                        .eq(OrgEmployeeDataGrant::getStatus, "active")
                        .eq(OrgEmployeeDataGrant::getDeleted, 0));
        if (!studentGrants.isEmpty()) return true;

        // Check team-level grant
        if (teamId != null) {
            List<OrgEmployeeDataGrant> teamGrants = dataGrantMapper.selectList(
                    new LambdaQueryWrapper<OrgEmployeeDataGrant>()
                            .eq(OrgEmployeeDataGrant::getGranteeEmployeeId, userId)
                            .eq(OrgEmployeeDataGrant::getTargetType, "team")
                            .eq(OrgEmployeeDataGrant::getTargetId, teamId)
                            .eq(OrgEmployeeDataGrant::getStatus, "active")
                            .eq(OrgEmployeeDataGrant::getDeleted, 0));
            if (!teamGrants.isEmpty()) return true;
        }

        return false;
    }
}
