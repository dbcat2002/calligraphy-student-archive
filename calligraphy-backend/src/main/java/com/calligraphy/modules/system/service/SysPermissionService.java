package com.calligraphy.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.calligraphy.modules.system.entity.SysEmployeeRole;
import com.calligraphy.modules.system.entity.SysPermission;
import com.calligraphy.modules.system.entity.SysRole;
import com.calligraphy.modules.system.entity.SysRolePermission;
import com.calligraphy.modules.system.mapper.SysEmployeeRoleMapper;
import com.calligraphy.modules.system.mapper.SysPermissionMapper;
import com.calligraphy.modules.system.mapper.SysRoleMapper;
import com.calligraphy.modules.system.mapper.SysRolePermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysPermissionService {

    private final SysEmployeeRoleMapper employeeRoleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRoleMapper roleMapper;

    public List<String> getPermCodesByEmployeeId(Long employeeId) {
        List<SysEmployeeRole> erList = employeeRoleMapper.selectList(
                new LambdaQueryWrapper<SysEmployeeRole>().eq(SysEmployeeRole::getEmployeeId, employeeId));
        if (erList.isEmpty()) return new ArrayList<>();

        List<Long> roleIds = erList.stream().map(SysEmployeeRole::getRoleId).collect(Collectors.toList());
        List<SysRolePermission> rpList = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().in(SysRolePermission::getRoleId, roleIds));
        if (rpList.isEmpty()) return new ArrayList<>();

        List<Long> permIds = rpList.stream().map(SysRolePermission::getPermissionId).distinct().collect(Collectors.toList());
        List<SysPermission> perms = permissionMapper.selectBatchIds(permIds);
        return perms.stream().map(SysPermission::getPermCode).collect(Collectors.toList());
    }

    public List<String> getRoleCodesByEmployeeId(Long employeeId) {
        List<SysEmployeeRole> erList = employeeRoleMapper.selectList(
                new LambdaQueryWrapper<SysEmployeeRole>().eq(SysEmployeeRole::getEmployeeId, employeeId));
        if (erList.isEmpty()) return new ArrayList<>();

        List<Long> roleIds = erList.stream().map(SysEmployeeRole::getRoleId).collect(Collectors.toList());
        List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
        return roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList());
    }
}
