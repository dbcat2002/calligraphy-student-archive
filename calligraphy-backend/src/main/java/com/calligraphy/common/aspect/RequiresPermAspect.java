package com.calligraphy.common.aspect;

import cn.dev33.satoken.stp.StpUtil;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.exception.BusinessException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.List;

@Aspect
@Component
public class RequiresPermAspect {

    @Around("@annotation(requiresPerm)")
    public Object around(ProceedingJoinPoint point, RequiresPerm requiresPerm) throws Throwable {
        String permCode = requiresPerm.value();
        try {
            long loginId = StpUtil.getLoginIdAsLong();

            // Admin role bypasses all permission checks
            List<String> roleList = StpUtil.getRoleList();
            if (roleList.contains("admin")) {
                return point.proceed();
            }

            if (!StpUtil.hasPermission(permCode)) {
                throw BusinessException.perm();
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            // Only wrap Sa-Token auth exceptions, not business logic errors
            if (e instanceof cn.dev33.satoken.exception.NotLoginException) {
                throw BusinessException.perm("未登录或会话过期");
            }
            throw e;
        }
        return point.proceed();
    }
}
