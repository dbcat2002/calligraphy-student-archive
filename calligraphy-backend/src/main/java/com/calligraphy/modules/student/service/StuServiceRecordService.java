package com.calligraphy.modules.student.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.student.dto.ServiceRecordCreateDTO;
import com.calligraphy.modules.student.entity.StuServiceRecord;
import com.calligraphy.modules.student.entity.StuStudent;
import com.calligraphy.modules.student.mapper.StuServiceRecordMapper;
import com.calligraphy.modules.student.mapper.StuStudentMapper;
import com.calligraphy.modules.student.vo.ServiceRecordVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import com.calligraphy.security.StudentPermissionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StuServiceRecordService extends ServiceImpl<StuServiceRecordMapper, StuServiceRecord> {

    private final StuStudentMapper studentMapper;
    private final SysEmployeeMapper employeeMapper;
    private final StudentPermissionChecker permissionChecker;

    public List<ServiceRecordVO> listByStudent(Long studentId) {
        List<StuServiceRecord> records = list(new LambdaQueryWrapper<StuServiceRecord>()
                .eq(StuServiceRecord::getStudentId, studentId)
                .eq(StuServiceRecord::getDeleted, 0)
                .orderByDesc(StuServiceRecord::getCreatedAt));

        Map<Long, String> empNameMap = buildEmpNameMap();

        return records.stream().map(r -> {
            ServiceRecordVO vo = new ServiceRecordVO();
            vo.setId(r.getId());
            vo.setStudentId(r.getStudentId());
            vo.setOwnerId(r.getOwnerId());
            vo.setOwnerName(empNameMap.getOrDefault(r.getOwnerId(), ""));
            vo.setStage(r.getStage());
            vo.setContent(r.getContent());
            vo.setServiceType(r.getServiceType());
            vo.setIntentLevelSnapshot(r.getIntentLevelSnapshot());
            vo.setRiskStatusSnapshot(r.getRiskStatusSnapshot());
            vo.setNextFollowupAt(r.getNextFollowupAt());
            vo.setCreatedAt(r.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(ServiceRecordCreateDTO dto) {
        Long userId = StpUtil.getLoginIdAsLong();
        StudentPermissionChecker.PermissionLevel level = permissionChecker.canEdit(userId, dto.getStudentId());
        if (level == StudentPermissionChecker.PermissionLevel.DENY) {
            throw BusinessException.perm("无权为该学员添加服务记录");
        }

        StuServiceRecord record = new StuServiceRecord();
        record.setStudentId(dto.getStudentId());
        record.setOwnerId(userId);
        record.setContent(dto.getContent());
        record.setServiceType(dto.getServiceType());
        record.setIntentLevelSnapshot(dto.getIntentLevelSnapshot());
        record.setRiskStatusSnapshot(dto.getRiskStatusSnapshot());
        record.setNextFollowupAt(dto.getNextFollowupAt());

        // Snapshot current stage
        StuStudent student = studentMapper.selectById(dto.getStudentId());
        if (student != null) {
            record.setStage(student.getCurrentStage());
        }

        save(record);

        // Update student lastFollowupAt
        StuStudent update = new StuStudent();
        update.setId(dto.getStudentId());
        update.setLastFollowupAt(LocalDateTime.now());
        studentMapper.updateById(update);

        return record.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ServiceRecordCreateDTO dto) {
        Long userId = StpUtil.getLoginIdAsLong();
        StudentPermissionChecker.PermissionLevel level = permissionChecker.canEdit(userId, dto.getStudentId());
        if (level == StudentPermissionChecker.PermissionLevel.DENY) {
            throw BusinessException.perm("无权编辑该学员的服务记录");
        }

        StuServiceRecord record = getById(id);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.param("服务记录不存在");
        }

        StuServiceRecord update = new StuServiceRecord();
        update.setId(id);
        if (dto.getContent() != null) update.setContent(dto.getContent());
        if (dto.getServiceType() != null) update.setServiceType(dto.getServiceType());
        if (dto.getIntentLevelSnapshot() != null) update.setIntentLevelSnapshot(dto.getIntentLevelSnapshot());
        if (dto.getRiskStatusSnapshot() != null) update.setRiskStatusSnapshot(dto.getRiskStatusSnapshot());
        if (dto.getNextFollowupAt() != null) update.setNextFollowupAt(dto.getNextFollowupAt());
        updateById(update);
    }

    public void delete(Long id) {
        StuServiceRecord record = getById(id);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.param("服务记录不存在");
        }
        Long userId = StpUtil.getLoginIdAsLong();
        StudentPermissionChecker.PermissionLevel level = permissionChecker.canEdit(userId, record.getStudentId());
        if (level == StudentPermissionChecker.PermissionLevel.DENY) {
            throw BusinessException.perm("无权删除该学员的服务记录");
        }
        removeById(id);
    }

    private Map<Long, String> buildEmpNameMap() {
        List<SysEmployee> employees = employeeMapper.selectList(
                new LambdaQueryWrapper<SysEmployee>().eq(SysEmployee::getDeleted, 0));
        return employees.stream().collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName, (a, b) -> a));
    }
}
