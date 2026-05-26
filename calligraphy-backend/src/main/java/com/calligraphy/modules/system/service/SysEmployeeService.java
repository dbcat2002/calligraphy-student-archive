package com.calligraphy.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.modules.system.dto.EmployeeQueryDTO;
import com.calligraphy.modules.org.entity.OrgTeam;
import com.calligraphy.modules.org.mapper.OrgTeamMapper;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.entity.SysRole;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import com.calligraphy.modules.system.mapper.SysRoleMapper;
import com.calligraphy.modules.system.vo.EmployeeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysEmployeeService extends ServiceImpl<SysEmployeeMapper, SysEmployee> {

    private final SysRoleMapper roleMapper;
    private final OrgTeamMapper teamMapper;

    public SysEmployee getByUsername(String username) {
        return getOne(new LambdaQueryWrapper<SysEmployee>()
                .eq(SysEmployee::getUsername, username)
                .eq(SysEmployee::getDeleted, 0));
    }

    public void updateLastLogin(Long id) {
        SysEmployee emp = new SysEmployee();
        emp.setId(id);
        emp.setLastLoginAt(LocalDateTime.now());
        updateById(emp);
    }

    public IPage<EmployeeVO> pageList(EmployeeQueryDTO dto) {
        LambdaQueryWrapper<SysEmployee> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dto.getKeyword())) {
            String kw = dto.getKeyword();
            wrapper.and(w -> w.like(SysEmployee::getUsername, kw)
                    .or().like(SysEmployee::getRealName, kw)
                    .or().like(SysEmployee::getPhone, kw));
        }
        if (dto.getTeamId() != null) {
            wrapper.eq(SysEmployee::getTeamId, dto.getTeamId());
        }
        if (dto.getPrimaryRoleId() != null) {
            wrapper.eq(SysEmployee::getPrimaryRoleId, dto.getPrimaryRoleId());
        }
        if (dto.getStatus() != null) {
            wrapper.eq(SysEmployee::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(SysEmployee::getCreatedAt);

        IPage<SysEmployee> page = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);

        // Build role name map
        List<SysRole> roles = roleMapper.selectList(null);
        Map<Long, String> roleNameMap = roles.stream()
                .collect(Collectors.toMap(SysRole::getId, SysRole::getRoleName, (a, b) -> a));

        // Build team name map
        List<OrgTeam> teams = teamMapper.selectList(new LambdaQueryWrapper<OrgTeam>().eq(OrgTeam::getDeleted, 0));
        Map<Long, String> teamNameMap = teams.stream()
                .collect(Collectors.toMap(OrgTeam::getId, OrgTeam::getTeamName, (a, b) -> a));

        IPage<EmployeeVO> voPage = page.convert(emp -> {
            EmployeeVO vo = new EmployeeVO();
            vo.setId(emp.getId());
            vo.setUsername(emp.getUsername());
            vo.setRealName(emp.getRealName());
            vo.setPhone(emp.getPhone());
            vo.setEmail(emp.getEmail());
            vo.setStatus(emp.getStatus());
            vo.setTeamId(emp.getTeamId());
            vo.setTeamName(emp.getTeamId() != null ? teamNameMap.getOrDefault(emp.getTeamId(), "") : "");
            vo.setPrimaryRoleId(emp.getPrimaryRoleId());
            vo.setPrimaryRoleName(roleNameMap.getOrDefault(emp.getPrimaryRoleId(), ""));
            vo.setLastLoginAt(emp.getLastLoginAt());
            vo.setLastLoginIp(emp.getLastLoginIp());
            vo.setRemark(emp.getRemark());
            vo.setCreatedAt(emp.getCreatedAt());
            vo.setUpdatedAt(emp.getUpdatedAt());
            return vo;
        });
        return voPage;
    }

    public EmployeeVO getDetail(Long id) {
        SysEmployee emp = getById(id);
        if (emp == null) {
            throw BusinessException.param("员工不存在");
        }
        List<SysRole> roles = roleMapper.selectList(null);
        Map<Long, String> roleNameMap = roles.stream()
                .collect(Collectors.toMap(SysRole::getId, SysRole::getRoleName, (a, b) -> a));

        List<OrgTeam> teams = teamMapper.selectList(new LambdaQueryWrapper<OrgTeam>().eq(OrgTeam::getDeleted, 0));
        Map<Long, String> teamNameMap = teams.stream()
                .collect(Collectors.toMap(OrgTeam::getId, OrgTeam::getTeamName, (a, b) -> a));

        EmployeeVO vo = new EmployeeVO();
        vo.setId(emp.getId());
        vo.setUsername(emp.getUsername());
        vo.setRealName(emp.getRealName());
        vo.setPhone(emp.getPhone());
        vo.setEmail(emp.getEmail());
        vo.setStatus(emp.getStatus());
        vo.setTeamId(emp.getTeamId());
        vo.setTeamName(emp.getTeamId() != null ? teamNameMap.getOrDefault(emp.getTeamId(), "") : "");
        vo.setPrimaryRoleId(emp.getPrimaryRoleId());
        vo.setPrimaryRoleName(roleNameMap.getOrDefault(emp.getPrimaryRoleId(), ""));
        vo.setLastLoginAt(emp.getLastLoginAt());
        vo.setLastLoginIp(emp.getLastLoginIp());
        vo.setRemark(emp.getRemark());
        vo.setCreatedAt(emp.getCreatedAt());
        vo.setUpdatedAt(emp.getUpdatedAt());
        return vo;
    }
}
