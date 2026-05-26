package com.calligraphy.modules.org.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.org.dto.DataGrantCreateDTO;
import com.calligraphy.modules.org.dto.DataGrantQueryDTO;
import com.calligraphy.modules.org.entity.OrgEmployeeDataGrant;
import com.calligraphy.modules.org.entity.OrgTeam;
import com.calligraphy.modules.org.mapper.OrgEmployeeDataGrantMapper;
import com.calligraphy.modules.org.mapper.OrgTeamMapper;
import com.calligraphy.modules.org.vo.DataGrantVO;
import com.calligraphy.modules.student.entity.StuStudent;
import com.calligraphy.modules.student.mapper.StuStudentMapper;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrgEmployeeDataGrantService extends ServiceImpl<OrgEmployeeDataGrantMapper, OrgEmployeeDataGrant> {

    private final SysEmployeeMapper employeeMapper;
    private final OrgTeamMapper teamMapper;
    private final StuStudentMapper studentMapper;

    public IPage<DataGrantVO> pageList(DataGrantQueryDTO dto) {
        LambdaQueryWrapper<OrgEmployeeDataGrant> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(OrgEmployeeDataGrant::getStatus, dto.getStatus());
        }
        if (StringUtils.hasText(dto.getTargetType())) {
            wrapper.eq(OrgEmployeeDataGrant::getTargetType, dto.getTargetType());
        }
        if (StringUtils.hasText(dto.getGrantType())) {
            wrapper.eq(OrgEmployeeDataGrant::getGrantType, dto.getGrantType());
        }

        wrapper.orderByDesc(OrgEmployeeDataGrant::getCreatedAt);

        IPage<OrgEmployeeDataGrant> page = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);

        // Build employee name map
        Set<Long> empIds = page.getRecords().stream()
                .flatMap(g -> {
                    Set<Long> ids = new java.util.HashSet<>();
                    ids.add(g.getGranteeEmployeeId());
                    if (g.getGrantedBy() != null) ids.add(g.getGrantedBy());
                    return ids.stream();
                }).collect(Collectors.toSet());
        Map<Long, String> empNameMap = new java.util.HashMap<>();
        if (!empIds.isEmpty()) {
            employeeMapper.selectBatchIds(empIds).forEach(e -> empNameMap.put(e.getId(), e.getRealName()));
        }

        // Filter by granteeName if specified
        if (StringUtils.hasText(dto.getGranteeName())) {
            List<SysEmployee> matchingEmployees = employeeMapper.selectList(
                    new LambdaQueryWrapper<SysEmployee>().like(SysEmployee::getRealName, dto.getGranteeName()));
            Set<Long> matchingIds = matchingEmployees.stream().map(SysEmployee::getId).collect(Collectors.toSet());
            wrapper.in(OrgEmployeeDataGrant::getGranteeEmployeeId, matchingIds);
            // Re-query with the additional filter
            page = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);
        }

        // Build team map for target name resolution
        Map<Long, String> teamNameMap = new java.util.HashMap<>();
        teamMapper.selectList(new LambdaQueryWrapper<OrgTeam>().eq(OrgTeam::getDeleted, 0))
                .forEach(t -> teamNameMap.put(t.getId(), t.getTeamName()));

        return page.convert(g -> {
            DataGrantVO vo = new DataGrantVO();
            vo.setId(g.getId());
            vo.setGranteeEmployeeId(g.getGranteeEmployeeId());
            vo.setGranteeEmployeeName(empNameMap.getOrDefault(g.getGranteeEmployeeId(), ""));
            vo.setTargetType(g.getTargetType());
            vo.setTargetId(g.getTargetId());
            // Resolve target name
            if ("team".equals(g.getTargetType())) {
                vo.setTargetName(teamNameMap.getOrDefault(g.getTargetId(), ""));
            } else {
                StuStudent stu = studentMapper.selectById(g.getTargetId());
                vo.setTargetName(stu != null ? stu.getName() : "");
            }
            vo.setGrantType(g.getGrantType());
            vo.setValidUntil(g.getValidUntil());
            vo.setGrantedBy(g.getGrantedBy());
            vo.setGrantedByName(g.getGrantedBy() != null ? empNameMap.getOrDefault(g.getGrantedBy(), "") : "");
            vo.setReason(g.getReason());
            // Determine effective status (auto-expire)
            if ("active".equals(g.getStatus()) && g.getValidUntil() != null
                    && g.getValidUntil().isBefore(LocalDateTime.now())) {
                vo.setStatus("expired");
            } else {
                vo.setStatus(g.getStatus());
            }
            vo.setCreatedAt(g.getCreatedAt());
            return vo;
        });
    }

    public void createGrant(DataGrantCreateDTO dto) {
        // Validate grantee exists
        SysEmployee grantee = employeeMapper.selectById(dto.getGranteeEmployeeId());
        if (grantee == null) {
            throw BusinessException.param("被授权人不存在");
        }

        OrgEmployeeDataGrant grant = new OrgEmployeeDataGrant();
        grant.setGranteeEmployeeId(dto.getGranteeEmployeeId());
        grant.setTargetType(dto.getTargetType());
        grant.setTargetId(dto.getTargetId());
        grant.setGrantType(dto.getGrantType() != null ? dto.getGrantType() : "read_only");
        grant.setValidUntil(dto.getValidUntil());
        grant.setGrantedBy(cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong());
        grant.setReason(dto.getReason());
        grant.setStatus("active");
        save(grant);
    }

    public void revokeGrant(Long id) {
        OrgEmployeeDataGrant grant = getById(id);
        if (grant == null) {
            throw BusinessException.param("授权记录不存在");
        }
        if (!"active".equals(grant.getStatus())) {
            throw BusinessException.param("只能撤销有效的授权");
        }

        OrgEmployeeDataGrant update = new OrgEmployeeDataGrant();
        update.setId(id);
        update.setStatus("revoked");
        updateById(update);
    }

    public DataGrantVO getDetail(Long id) {
        OrgEmployeeDataGrant grant = getById(id);
        if (grant == null) {
            throw BusinessException.param("授权记录不存在");
        }

        DataGrantVO vo = new DataGrantVO();
        vo.setId(grant.getId());
        vo.setGranteeEmployeeId(grant.getGranteeEmployeeId());
        SysEmployee grantee = employeeMapper.selectById(grant.getGranteeEmployeeId());
        vo.setGranteeEmployeeName(grantee != null ? grantee.getRealName() : "");
        vo.setTargetType(grant.getTargetType());
        vo.setTargetId(grant.getTargetId());
        if ("team".equals(grant.getTargetType())) {
            OrgTeam team = teamMapper.selectById(grant.getTargetId());
            vo.setTargetName(team != null ? team.getTeamName() : "");
        } else {
            vo.setTargetName("");
        }
        vo.setGrantType(grant.getGrantType());
        vo.setValidUntil(grant.getValidUntil());
        vo.setGrantedBy(grant.getGrantedBy());
        if (grant.getGrantedBy() != null) {
            SysEmployee granter = employeeMapper.selectById(grant.getGrantedBy());
            vo.setGrantedByName(granter != null ? granter.getRealName() : "");
        }
        vo.setReason(grant.getReason());
        if ("active".equals(grant.getStatus()) && grant.getValidUntil() != null
                && grant.getValidUntil().isBefore(LocalDateTime.now())) {
            vo.setStatus("expired");
        } else {
            vo.setStatus(grant.getStatus());
        }
        vo.setCreatedAt(grant.getCreatedAt());
        return vo;
    }
}
