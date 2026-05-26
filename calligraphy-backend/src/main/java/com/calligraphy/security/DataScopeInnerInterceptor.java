package com.calligraphy.security;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import com.calligraphy.common.annotation.DataScope;
import com.calligraphy.modules.org.entity.OrgEmployeeDataGrant;
import com.calligraphy.modules.org.entity.OrgSupervisorMember;
import com.calligraphy.modules.org.mapper.OrgEmployeeDataGrantMapper;
import com.calligraphy.modules.org.mapper.OrgSupervisorMemberMapper;
import com.calligraphy.modules.student.entity.StuOwnerHistory;
import com.calligraphy.modules.student.mapper.StuOwnerHistoryMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
public class DataScopeInnerInterceptor implements InnerInterceptor {

    @Lazy
    @Autowired
    private OrgSupervisorMemberMapper supervisorMemberMapper;

    @Lazy
    @Autowired
    private OrgEmployeeDataGrantMapper dataGrantMapper;

    @Override
    public void beforeQuery(Executor executor, MappedStatement ms, Object parameter, RowBounds rowBounds, ResultHandler resultHandler, org.apache.ibatis.mapping.BoundSql boundSql) throws SQLException {
        String mappedStatementId = ms.getId();
        DataScope dataScope = findDataScopeAnnotation(mappedStatementId);
        if (dataScope == null) {
            return;
        }

        try {
            Long userId = StpUtil.getLoginIdAsLong();
            List<String> roleList = StpUtil.getRoleList();

            // Admin sees everything
            if (roleList.contains("admin")) {
                return;
            }

            String scopeSql = buildStudentScopeSql(userId, roleList);
            if (scopeSql != null) {
                String originalSql = boundSql.getSql();
                String newSql = "SELECT * FROM (" + originalSql + ") _datascope_wrapper WHERE " + scopeSql;
                try {
                    java.lang.reflect.Field field = boundSql.getClass().getDeclaredField("sql");
                    field.setAccessible(true);
                    field.set(boundSql, newSql);
                } catch (NoSuchFieldException | IllegalAccessException ex) {
                    log.warn("Failed to modify SQL for DataScope: {}", ex.getMessage());
                }
            }
        } catch (Exception e) {
            log.debug("DataScope interceptor skipped: {}", e.getMessage());
        }
    }

    private DataScope findDataScopeAnnotation(String mappedStatementId) {
        try {
            String className = mappedStatementId.substring(0, mappedStatementId.lastIndexOf("."));
            String methodName = mappedStatementId.substring(mappedStatementId.lastIndexOf(".") + 1);
            Class<?> clazz = Class.forName(className);
            for (java.lang.reflect.Method method : clazz.getDeclaredMethods()) {
                if (method.getName().equals(methodName) && method.isAnnotationPresent(DataScope.class)) {
                    return method.getAnnotation(DataScope.class);
                }
            }
        } catch (ClassNotFoundException e) {
            // Ignore
        }
        return null;
    }

    private String buildStudentScopeSql(Long userId, List<String> roleList) {
        if (userId == null || userId <= 0) {
            return null;
        }
        // Validate: all values concatenated into SQL originate from server session or DB queries,
        // never from user input. Numeric validation is defense-in-depth.
        String uid = String.valueOf(userId);
        StringBuilder sb = new StringBuilder();
        sb.append("(");

        // 1. Current owner
        sb.append("current_owner_id = ").append(uid);

        // 2. Current supervisor
        sb.append(" OR current_supervisor_id = ").append(uid);

        // 3. Supervisor: can see subordinate members' students
        boolean isSupervisor = roleList.stream().anyMatch(r -> r.endsWith("_supervisor"));
        if (isSupervisor) {
            List<OrgSupervisorMember> activeRelations = supervisorMemberMapper.selectList(
                    new LambdaQueryWrapper<OrgSupervisorMember>()
                            .eq(OrgSupervisorMember::getSupervisorId, userId)
                            .eq(OrgSupervisorMember::getStatus, "active"));
            if (!activeRelations.isEmpty()) {
                String memberIds = activeRelations.stream()
                        .map(OrgSupervisorMember::getMemberId)
                        .filter(id -> id != null && id > 0)
                        .distinct()
                        .map(String::valueOf)
                        .collect(Collectors.joining(","));
                if (!memberIds.isEmpty()) {
                    sb.append(" OR current_owner_id IN (").append(memberIds).append(")");
                }
            }
        }

        // 4. Owner history (historical ownership)
        sb.append(" OR EXISTS (SELECT 1 FROM stu_owner_history ooh WHERE ooh.student_id = _datascope_wrapper.id AND ooh.owner_id = ").append(uid).append(")");

        // 5. Data grant: student level
        sb.append(" OR EXISTS (SELECT 1 FROM org_employee_data_grant odg WHERE odg.grantee_employee_id = ").append(uid)
                .append(" AND odg.target_type = 'student' AND odg.target_id = _datascope_wrapper.id AND odg.status = 'active' AND odg.deleted = 0)");

        // 6. Data grant: team level
        sb.append(" OR EXISTS (SELECT 1 FROM org_employee_data_grant odg2 WHERE odg2.grantee_employee_id = ").append(uid)
                .append(" AND odg2.target_type = 'team' AND odg2.target_id = _datascope_wrapper.current_team_id AND odg2.status = 'active' AND odg2.deleted = 0)");

        sb.append(")");
        return sb.toString();
    }
}
