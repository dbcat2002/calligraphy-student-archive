package com.calligraphy.modules.log.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.modules.log.dto.LogLoginQueryDTO;
import com.calligraphy.modules.log.entity.LogLogin;
import com.calligraphy.modules.log.mapper.LogLoginMapper;
import com.calligraphy.modules.log.vo.LogLoginVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import com.calligraphy.modules.system.service.SysPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LogLoginService extends ServiceImpl<LogLoginMapper, LogLogin> {

    private final SysPermissionService permissionService;
    private final SysEmployeeMapper employeeMapper;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public IPage<LogLoginVO> pageList(LogLoginQueryDTO dto) {
        LambdaQueryWrapper<LogLogin> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dto.getUsername())) {
            wrapper.like(LogLogin::getUsername, dto.getUsername());
        }
        if (StringUtils.hasText(dto.getLoginIp())) {
            wrapper.like(LogLogin::getLoginIp, dto.getLoginIp());
        }
        if (dto.getSuccess() != null) {
            wrapper.eq(LogLogin::getSuccess, dto.getSuccess());
        }
        if (StringUtils.hasText(dto.getStartTime())) {
            wrapper.ge(LogLogin::getLoginAt, LocalDateTime.parse(dto.getStartTime(), FMT));
        }
        if (StringUtils.hasText(dto.getEndTime())) {
            wrapper.le(LogLogin::getLoginAt, LocalDateTime.parse(dto.getEndTime(), FMT));
        }

        // Data scope
        long empId = StpUtil.getLoginIdAsLong();
        List<String> roleCodes = permissionService.getRoleCodesByEmployeeId(empId);
        if (!roleCodes.contains("admin")) {
            if (roleCodes.contains("training_camp_supervisor") || roleCodes.contains("companion_camp_supervisor") || roleCodes.contains("member_service_supervisor")) {
                // Supervisor sees team members' login logs
                SysEmployee me = employeeMapper.selectById(empId);
                if (me != null && me.getTeamId() != null) {
                    List<Long> teamEmpIds = employeeMapper.selectList(
                            new LambdaQueryWrapper<SysEmployee>().eq(SysEmployee::getTeamId, me.getTeamId())
                    ).stream().map(SysEmployee::getId).collect(Collectors.toList());
                    if (!teamEmpIds.isEmpty()) {
                        wrapper.in(LogLogin::getEmployeeId, teamEmpIds);
                    } else {
                        wrapper.eq(LogLogin::getEmployeeId, empId);
                    }
                } else {
                    wrapper.eq(LogLogin::getEmployeeId, empId);
                }
            } else {
                wrapper.eq(LogLogin::getEmployeeId, empId);
            }
        }

        wrapper.orderByDesc(LogLogin::getLoginAt);
        IPage<LogLogin> page = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);
        return page.convert(this::toVO);
    }

    public void recordLogin(Long employeeId, String username, String ip, String userAgent, boolean success, String failReason) {
        LogLogin log = new LogLogin();
        log.setEmployeeId(employeeId);
        log.setUsername(username);
        log.setLoginAt(LocalDateTime.now());
        log.setLoginIp(ip);
        log.setUserAgent(userAgent);
        log.setSuccess(success);
        log.setFailReason(failReason);
        save(log);
    }

    private LogLoginVO toVO(LogLogin entity) {
        LogLoginVO vo = new LogLoginVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
