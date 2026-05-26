package com.calligraphy.common.aspect;

import cn.dev33.satoken.stp.StpUtil;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.modules.log.entity.LogOperation;
import com.calligraphy.modules.log.service.LogOperationService;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.service.SysEmployeeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private static final int MAX_DATA_LENGTH = 64 * 1024;
    private static final String TRUNCATION_MARKER = "\n...[TRUNCATED: exceeded 64KB]";
    private static final Set<String> FIELD_BLACKLIST = Set.of(
            "password", "token", "accessToken", "refreshToken", "secret", "credential"
    );

    // target → Spring bean name; uses getById for IService, selectById for Mapper
    private static final Map<String, String> TARGET_BEAN = Map.of(
            "student", "stuStudentService",
            "transfer", "stuTransferService",
            "employee", "sysEmployeeService",
            "team", "orgTeamService",
            "order", "orderRecordService",
            "opportunity", "oppOpportunityService",
            "tag", "stuTagService",
            "data_grant", "orgEmployeeDataGrantService",
            "supervisor_member", "orgSupervisorMemberService"
    );

    // target → uses mapper selectById instead of service getById
    private static final Map<String, String> TARGET_MAPPER = Map.of(
            "role", "sysRoleMapper"
    );

    private final LogOperationService logOperationService;
    private final ObjectMapper objectMapper;
    private final SysEmployeeService employeeService;
    private final ApplicationContext applicationContext;

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint point, OperationLog operationLog) throws Throwable {
        LogOperation logEntry = new LogOperation();
        logEntry.setRequestId(UUID.randomUUID().toString().replace("-", ""));
        logEntry.setAction(operationLog.action());
        logEntry.setTargetType(operationLog.target());
        logEntry.setCreatedAt(LocalDateTime.now());

        Long operatorId = null;
        String operatorName = "";
        try {
            operatorId = Long.valueOf(StpUtil.getLoginIdAsString());
            logEntry.setOperatorId(operatorId);
            SysEmployee emp = employeeService.getById(operatorId);
            if (emp != null) operatorName = emp.getRealName();
            logEntry.setOperatorName(operatorName);
        } catch (Exception ignored) {}

        // Extract targetId from @PathVariable("id")
        Long targetId = null;
        try {
            MethodSignature sig = (MethodSignature) point.getSignature();
            Method method = sig.getMethod();
            Annotation[][] paramAnnotations = method.getParameterAnnotations();
            String[] paramNames = sig.getParameterNames();
            Object[] args = point.getArgs();

            for (int i = 0; i < paramAnnotations.length; i++) {
                for (Annotation ann : paramAnnotations[i]) {
                    if (ann instanceof org.springframework.web.bind.annotation.PathVariable) {
                        org.springframework.web.bind.annotation.PathVariable pv = (org.springframework.web.bind.annotation.PathVariable) ann;
                        String name = pv.value().isEmpty() ? (paramNames != null && i < paramNames.length ? paramNames[i] : "") : pv.value();
                        if ("id".equals(name) && args[i] != null) {
                            targetId = Long.valueOf(args[i].toString());
                            logEntry.setTargetId(targetId);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        // Get IP and UA
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            String ip = req.getHeader("X-Forwarded-For");
            if (ip == null || ip.isEmpty()) ip = req.getHeader("X-Real-IP");
            if (ip == null || ip.isEmpty()) ip = req.getRemoteAddr();
            logEntry.setIp(ip);
            logEntry.setUserAgent(req.getHeader("User-Agent"));
        }

        // Record beforeData: query DB for current state before mutation
        if (operationLog.recordDiff() && targetId != null) {
            Object beforeSnapshot = queryBeforeSnapshot(operationLog.target(), targetId);
            if (beforeSnapshot != null) {
                try {
                    logEntry.setBeforeData(sanitizeAndTruncate(objectMapper.writeValueAsString(beforeSnapshot)));
                } catch (Exception e) {
                    log.warn("Failed to serialize beforeData", e);
                }
            }
        }

        try {
            Object result = point.proceed();
            logEntry.setSuccess(true);

            // Record afterData: query DB for new state after mutation
            if (operationLog.recordDiff() && targetId != null) {
                Object afterSnapshot = queryBeforeSnapshot(operationLog.target(), targetId);
                if (afterSnapshot != null) {
                    try {
                        logEntry.setAfterData(sanitizeAndTruncate(objectMapper.writeValueAsString(afterSnapshot)));
                    } catch (Exception e) {
                        log.warn("Failed to serialize afterData", e);
                    }
                }
            }

            return result;
        } catch (Exception e) {
            logEntry.setSuccess(false);
            logEntry.setFailReason(e.getMessage());
            throw e;
        } finally {
            try {
                logOperationService.saveAsync(logEntry);
            } catch (Exception e) {
                log.warn("Failed to save operation log", e);
            }
        }
    }

    private Object queryBeforeSnapshot(String target, Long targetId) {
        // Try mapper-based lookup first (for targets without a dedicated Service)
        String mapperName = TARGET_MAPPER.get(target);
        if (mapperName != null) {
            try {
                Object mapper = applicationContext.getBean(mapperName);
                Method selectById = mapper.getClass().getMethod("selectById", Object.class);
                return selectById.invoke(mapper, targetId);
            } catch (Exception e) {
                log.debug("Could not query before snapshot via mapper for target={}, id={}", target, targetId);
                return null;
            }
        }
        // Try service-based lookup
        String beanName = TARGET_BEAN.get(target);
        if (beanName == null) return null;
        try {
            Object service = applicationContext.getBean(beanName);
            Method getById = service.getClass().getMethod("getById", Object.class);
            return getById.invoke(service, targetId);
        } catch (Exception e) {
            log.debug("Could not query before snapshot for target={}, id={}", target, targetId);
            return null;
        }
    }

    private String sanitizeAndTruncate(String json) {
        if (json == null) return null;
        for (String field : FIELD_BLACKLIST) {
            json = json.replaceAll("(?i)\"" + field + "\"\\s*:\\s*\"[^\"]*\"", "\"" + field + "\":\"***\"");
            json = json.replaceAll("(?i)\"" + field + "\"\\s*:\\s*\\d+", "\"" + field + "\":\"***\"");
        }
        if (json.length() > MAX_DATA_LENGTH) {
            json = json.substring(0, MAX_DATA_LENGTH) + TRUNCATION_MARKER;
        }
        return json;
    }
}
