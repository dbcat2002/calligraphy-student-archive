package com.calligraphy.modules.opportunity.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.opportunity.dto.OpportunityCreateDTO;
import com.calligraphy.modules.opportunity.dto.OpportunityQueryDTO;
import com.calligraphy.modules.opportunity.dto.OpportunityUpdateDTO;
import com.calligraphy.modules.opportunity.entity.OppOpportunity;
import com.calligraphy.modules.opportunity.mapper.OppOpportunityMapper;
import com.calligraphy.modules.opportunity.vo.OpportunityVO;
import com.calligraphy.modules.student.entity.StuStudent;
import com.calligraphy.modules.student.mapper.StuStudentMapper;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OppOpportunityService extends ServiceImpl<OppOpportunityMapper, OppOpportunity> {

    private final StuStudentMapper studentMapper;
    private final SysEmployeeMapper employeeMapper;

    public IPage<OpportunityVO> pageList(OpportunityQueryDTO dto) {
        LambdaQueryWrapper<OppOpportunity> wrapper = new LambdaQueryWrapper<OppOpportunity>()
                .eq(OppOpportunity::getDeleted, 0);

        if (dto.getStudentId() != null) {
            wrapper.eq(OppOpportunity::getStudentId, dto.getStudentId());
        }
        if (StringUtils.hasText(dto.getProductType())) {
            wrapper.eq(OppOpportunity::getProductType, dto.getProductType());
        }
        if (StringUtils.hasText(dto.getIntentLevel())) {
            wrapper.eq(OppOpportunity::getIntentLevel, dto.getIntentLevel());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(OppOpportunity::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(OppOpportunity::getCreatedAt);

        IPage<OppOpportunity> page = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);

        List<Long> studentIds = page.getRecords().stream().map(OppOpportunity::getStudentId).distinct().collect(Collectors.toList());
        List<Long> ownerIds = page.getRecords().stream().map(OppOpportunity::getOwnerId).filter(id -> id != null).distinct().collect(Collectors.toList());

        Map<Long, String> studentNameMap = studentIds.isEmpty() ? Map.of() :
                studentMapper.selectBatchIds(studentIds).stream().collect(Collectors.toMap(StuStudent::getId, StuStudent::getName));
        Map<Long, String> ownerNameMap = ownerIds.isEmpty() ? Map.of() :
                employeeMapper.selectBatchIds(ownerIds).stream().collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName));

        IPage<OpportunityVO> result = page.convert(opp -> toVO(opp, studentNameMap, ownerNameMap));

        if (StringUtils.hasText(dto.getStudentName())) {
            String nameKeyword = dto.getStudentName();
            List<OpportunityVO> filtered = result.getRecords().stream()
                    .filter(vo -> vo.getStudentName() != null && vo.getStudentName().contains(nameKeyword))
                    .collect(Collectors.toList());
            result.setRecords(filtered);
            result.setTotal(filtered.size());
        }

        return result;
    }

    public List<OpportunityVO> listByStudent(Long studentId) {
        LambdaQueryWrapper<OppOpportunity> wrapper = new LambdaQueryWrapper<OppOpportunity>()
                .eq(OppOpportunity::getStudentId, studentId)
                .eq(OppOpportunity::getDeleted, 0)
                .orderByDesc(OppOpportunity::getCreatedAt);
        List<OppOpportunity> opps = list(wrapper);

        StuStudent student = studentMapper.selectById(studentId);
        Map<Long, String> ownerNameMap = opps.stream()
                .map(OppOpportunity::getOwnerId).filter(id -> id != null).distinct()
                .collect(Collectors.toList()).isEmpty() ? Map.of() :
                employeeMapper.selectBatchIds(opps.stream().map(OppOpportunity::getOwnerId).filter(id -> id != null).distinct().collect(Collectors.toList()))
                        .stream().collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName));

        return opps.stream().map(opp -> {
            OpportunityVO vo = new OpportunityVO();
            vo.setId(opp.getId());
            vo.setOppNo(opp.getId().toString());
            vo.setStudentId(opp.getStudentId());
            vo.setStudentName(student != null ? student.getName() : "");
            vo.setOwnerId(opp.getOwnerId());
            vo.setOwnerName(opp.getOwnerId() != null ? ownerNameMap.getOrDefault(opp.getOwnerId(), "") : "");
            vo.setProductType(opp.getProductType());
            vo.setIntentLevel(opp.getIntentLevel());
            vo.setExpectedAmount(opp.getExpectedAmount());
            vo.setExpectedDealAt(opp.getExpectedDealAt());
            vo.setStatus(opp.getStatus());
            vo.setDescription(opp.getDescription());
            vo.setNextAction(opp.getNextAction());
            vo.setCreatedAt(opp.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createOpportunity(OpportunityCreateDTO dto) {
        StuStudent student = studentMapper.selectById(dto.getStudentId());
        if (student == null || student.getDeleted() == 1) {
            throw BusinessException.param("学员不存在");
        }

        OppOpportunity opp = new OppOpportunity();
        opp.setStudentId(dto.getStudentId());
        opp.setOwnerId(dto.getOwnerId() != null ? dto.getOwnerId() : StpUtil.getLoginIdAsLong());
        opp.setProductType(dto.getProductType());
        opp.setIntentLevel(dto.getIntentLevel());
        opp.setExpectedAmount(dto.getExpectedAmount());
        opp.setStatus("open");
        opp.setDescription(dto.getDescription());
        opp.setNextAction(dto.getNextAction());

        if (StringUtils.hasText(dto.getExpectedDealAt())) {
            opp.setExpectedDealAt(LocalDateTime.parse(dto.getExpectedDealAt() + " 00:00:00",
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }

        save(opp);

        // Sync student intent_level if this opp has higher intent
        if (dto.getIntentLevel() != null) {
            String currentIntent = student.getIntentLevel();
            if (currentIntent == null || dto.getIntentLevel().compareTo(currentIntent) < 0) {
                StuStudent update = new StuStudent();
                update.setId(student.getId());
                update.setIntentLevel(dto.getIntentLevel());
                studentMapper.updateById(update);
            }
        }

        return opp.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateOpportunity(Long id, OpportunityUpdateDTO dto) {
        OppOpportunity opp = getById(id);
        if (opp == null || opp.getDeleted() == 1) {
            throw BusinessException.param("商机不存在");
        }

        OppOpportunity update = new OppOpportunity();
        update.setId(id);

        if (dto.getProductType() != null) update.setProductType(dto.getProductType());
        if (dto.getIntentLevel() != null) update.setIntentLevel(dto.getIntentLevel());
        if (dto.getExpectedAmount() != null) update.setExpectedAmount(dto.getExpectedAmount());
        if (dto.getExpectedDealAt() != null) {
            update.setExpectedDealAt(LocalDateTime.parse(dto.getExpectedDealAt() + " 00:00:00",
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        if (dto.getStatus() != null) update.setStatus(dto.getStatus());
        if (dto.getDescription() != null) update.setDescription(dto.getDescription());
        if (dto.getNextAction() != null) update.setNextAction(dto.getNextAction());

        updateById(update);
    }

    private OpportunityVO toVO(OppOpportunity opp, Map<Long, String> studentNameMap, Map<Long, String> ownerNameMap) {
        OpportunityVO vo = new OpportunityVO();
        vo.setId(opp.getId());
        vo.setOppNo("OP" + opp.getId().toString().substring(Math.max(0, opp.getId().toString().length() - 10)));
        vo.setStudentId(opp.getStudentId());
        vo.setStudentName(studentNameMap.getOrDefault(opp.getStudentId(), ""));
        vo.setOwnerId(opp.getOwnerId());
        vo.setOwnerName(opp.getOwnerId() != null ? ownerNameMap.getOrDefault(opp.getOwnerId(), "") : "");
        vo.setProductType(opp.getProductType());
        vo.setIntentLevel(opp.getIntentLevel());
        vo.setExpectedAmount(opp.getExpectedAmount());
        vo.setExpectedDealAt(opp.getExpectedDealAt());
        vo.setStatus(opp.getStatus());
        vo.setDescription(opp.getDescription());
        vo.setNextAction(opp.getNextAction());
        vo.setCreatedAt(opp.getCreatedAt());
        return vo;
    }
}
