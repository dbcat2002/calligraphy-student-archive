package com.calligraphy.modules.log.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.modules.log.dto.LogOperationQueryDTO;
import com.calligraphy.modules.log.entity.LogOperation;
import com.calligraphy.modules.log.mapper.LogOperationMapper;
import com.calligraphy.modules.log.vo.LogOperationVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import com.calligraphy.modules.system.service.SysPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LogOperationService extends ServiceImpl<LogOperationMapper, LogOperation> {

    private final SysPermissionService permissionService;
    private final SysEmployeeMapper employeeMapper;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Async
    public void saveAsync(LogOperation logEntry) {
        save(logEntry);
    }

    public IPage<LogOperationVO> pageList(LogOperationQueryDTO dto) {
        LambdaQueryWrapper<LogOperation> wrapper = buildWrapper(dto);
        applyDataScope(wrapper);
        wrapper.orderByDesc(LogOperation::getCreatedAt);

        IPage<LogOperation> page = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);
        return page.convert(this::toVO);
    }

    public LogOperationVO getDetail(Long id) {
        LogOperation entity = getById(id);
        return entity != null ? toVO(entity) : null;
    }

    public List<LogOperationVO> listByStudent(Long studentId) {
        LambdaQueryWrapper<LogOperation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogOperation::getTargetType, "student")
                .eq(LogOperation::getTargetId, studentId);
        // Also check transfer/chat logs related to this student
        wrapper.or(w -> w.eq(LogOperation::getTargetType, "transfer")
                        .eq(LogOperation::getTargetId, studentId))
                .or(w -> w.eq(LogOperation::getTargetType, "student_import")
                        .eq(LogOperation::getTargetId, studentId));
        applyDataScope(wrapper);
        wrapper.orderByDesc(LogOperation::getCreatedAt);
        wrapper.last("LIMIT 100");

        return list(wrapper).stream().map(this::toVO).collect(Collectors.toList());
    }

    private LambdaQueryWrapper<LogOperation> buildWrapper(LogOperationQueryDTO dto) {
        LambdaQueryWrapper<LogOperation> wrapper = new LambdaQueryWrapper<>();
        if (dto.getOperatorId() != null) {
            wrapper.eq(LogOperation::getOperatorId, dto.getOperatorId());
        }
        if (StringUtils.hasText(dto.getOperatorName())) {
            wrapper.like(LogOperation::getOperatorName, dto.getOperatorName());
        }
        if (StringUtils.hasText(dto.getTargetType())) {
            wrapper.eq(LogOperation::getTargetType, dto.getTargetType());
        }
        if (dto.getTargetId() != null) {
            wrapper.eq(LogOperation::getTargetId, dto.getTargetId());
        }
        if (StringUtils.hasText(dto.getAction())) {
            wrapper.eq(LogOperation::getAction, dto.getAction());
        }
        if (dto.getSuccess() != null) {
            wrapper.eq(LogOperation::getSuccess, dto.getSuccess());
        }
        if (StringUtils.hasText(dto.getStartTime())) {
            wrapper.ge(LogOperation::getCreatedAt, LocalDateTime.parse(dto.getStartTime(), FMT));
        }
        if (StringUtils.hasText(dto.getEndTime())) {
            wrapper.le(LogOperation::getCreatedAt, LocalDateTime.parse(dto.getEndTime(), FMT));
        }
        if (StringUtils.hasText(dto.getKeyword())) {
            String kw = dto.getKeyword();
            wrapper.and(w -> w.like(LogOperation::getRequestId, kw)
                    .or().like(LogOperation::getIp, kw)
                    .or().like(LogOperation::getRemark, kw));
        }
        return wrapper;
    }

    private void applyDataScope(LambdaQueryWrapper<LogOperation> wrapper) {
        long empId = StpUtil.getLoginIdAsLong();
        List<String> roleCodes = permissionService.getRoleCodesByEmployeeId(empId);

        if (roleCodes.contains("admin")) {
            // Admin sees all
            return;
        }
        if (roleCodes.contains("training_camp_supervisor") || roleCodes.contains("companion_camp_supervisor") || roleCodes.contains("member_service_supervisor")) {
            // Supervisor sees team members' logs
            SysEmployee me = employeeMapper.selectById(empId);
            if (me != null && me.getTeamId() != null) {
                List<Long> teamEmpIds = employeeMapper.selectList(
                        new LambdaQueryWrapper<SysEmployee>().eq(SysEmployee::getTeamId, me.getTeamId())
                ).stream().map(SysEmployee::getId).collect(Collectors.toList());
                if (!teamEmpIds.isEmpty()) {
                    wrapper.in(LogOperation::getOperatorId, teamEmpIds);
                } else {
                    wrapper.eq(LogOperation::getOperatorId, empId);
                }
            } else {
                wrapper.eq(LogOperation::getOperatorId, empId);
            }
        } else {
            // Regular employee sees own logs only
            wrapper.eq(LogOperation::getOperatorId, empId);
        }
    }

    private LogOperationVO toVO(LogOperation entity) {
        LogOperationVO vo = new LogOperationVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
