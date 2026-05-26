package com.calligraphy.modules.auth.service;

import cn.dev33.satoken.stp.StpUtil;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.auth.dto.ChangePasswordDTO;
import com.calligraphy.modules.auth.dto.LoginDTO;
import com.calligraphy.modules.log.service.LogLoginService;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.entity.SysRole;
import com.calligraphy.modules.system.mapper.SysRoleMapper;
import com.calligraphy.modules.system.service.SysEmployeeService;
import com.calligraphy.modules.system.service.SysPermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysEmployeeService employeeService;
    private final SysPermissionService permissionService;
    private final SysRoleMapper roleMapper;
    private final LogLoginService logLoginService;

    public Map<String, Object> login(LoginDTO dto) {
        String ip = getClientIp();
        String ua = getClientUserAgent();
        SysEmployee employee = employeeService.getByUsername(dto.getUsername());

        if (employee == null) {
            logLoginService.recordLogin(null, dto.getUsername(), ip, ua, false, "账号不存在");
            throw BusinessException.param("账号或密码错误");
        }
        if (employee.getStatus() != 1) {
            logLoginService.recordLogin(employee.getId(), dto.getUsername(), ip, ua, false, "账号已禁用");
            throw BusinessException.biz(2001, "账号已被禁用");
        }
        if (!BCrypt.checkpw(dto.getPassword(), employee.getPassword())) {
            logLoginService.recordLogin(employee.getId(), dto.getUsername(), ip, ua, false, "密码错误");
            throw BusinessException.param("账号或密码错误");
        }

        StpUtil.login(employee.getId());
        employeeService.updateLastLogin(employee.getId());
        logLoginService.recordLogin(employee.getId(), dto.getUsername(), ip, ua, true, null);

        Map<String, Object> result = new HashMap<>();
        result.put("token", StpUtil.getTokenValue());
        result.put("employeeId", employee.getId());
        result.put("realName", employee.getRealName());
        return result;
    }

    public Map<String, Object> me() {
        long employeeId = StpUtil.getLoginIdAsLong();
        SysEmployee employee = employeeService.getById(employeeId);
        if (employee == null) {
            throw BusinessException.param("用户不存在");
        }

        List<String> permCodes = permissionService.getPermCodesByEmployeeId(employeeId);
        List<String> roleCodes = permissionService.getRoleCodesByEmployeeId(employeeId);

        // Resolve role name
        String primaryRoleName = "";
        if (employee.getPrimaryRoleId() != null) {
            SysRole role = roleMapper.selectById(employee.getPrimaryRoleId());
            if (role != null) primaryRoleName = role.getRoleName();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", employee.getId());
        result.put("username", employee.getUsername());
        result.put("realName", employee.getRealName());
        result.put("phone", employee.getPhone());
        result.put("email", employee.getEmail());
        result.put("avatar", employee.getAvatar());
        result.put("teamId", employee.getTeamId());
        result.put("primaryRoleId", employee.getPrimaryRoleId());
        result.put("primaryRoleName", primaryRoleName);
        result.put("permissions", permCodes);
        result.put("roleCodes", roleCodes);
        result.put("status", employee.getStatus());
        return result;
    }

    public void changePassword(ChangePasswordDTO dto) {
        long employeeId = StpUtil.getLoginIdAsLong();
        SysEmployee employee = employeeService.getById(employeeId);
        if (employee == null) {
            throw BusinessException.param("用户不存在");
        }
        if (!BCrypt.checkpw(dto.getOldPassword(), employee.getPassword())) {
            throw BusinessException.param("旧密码错误");
        }
        SysEmployee update = new SysEmployee();
        update.setId(employeeId);
        update.setPassword(BCrypt.hashpw(dto.getNewPassword(), BCrypt.gensalt()));
        employeeService.updateById(update);
    }

    private String getClientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest req = attrs.getRequest();
                String ip = req.getHeader("X-Forwarded-For");
                if (ip == null || ip.isEmpty()) ip = req.getHeader("X-Real-IP");
                if (ip == null || ip.isEmpty()) ip = req.getRemoteAddr();
                return ip;
            }
        } catch (Exception ignored) {}
        return "unknown";
    }

    private String getClientUserAgent() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                return attrs.getRequest().getHeader("User-Agent");
            }
        } catch (Exception ignored) {}
        return null;
    }
}
