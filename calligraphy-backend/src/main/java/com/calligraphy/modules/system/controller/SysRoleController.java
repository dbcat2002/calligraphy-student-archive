package com.calligraphy.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.system.dto.RoleCreateDTO;
import com.calligraphy.modules.system.dto.RoleUpdateDTO;
import com.calligraphy.modules.system.entity.SysEmployeeRole;
import com.calligraphy.modules.system.entity.SysRole;
import com.calligraphy.modules.system.entity.SysRolePermission;
import com.calligraphy.modules.system.mapper.SysEmployeeRoleMapper;
import com.calligraphy.modules.system.mapper.SysRoleMapper;
import com.calligraphy.modules.system.mapper.SysRolePermissionMapper;
import com.calligraphy.modules.system.vo.RoleVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/system/role")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleMapper roleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysEmployeeRoleMapper employeeRoleMapper;

    @GetMapping("/list")
    @RequiresPerm("role:view")
    public R<List<RoleVO>> list() {
        List<SysRole> roles = roleMapper.selectList(
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getSortOrder));

        List<RoleVO> voList = roles.stream().map(role -> {
            RoleVO vo = new RoleVO();
            vo.setId(role.getId());
            vo.setRoleCode(role.getRoleCode());
            vo.setRoleName(role.getRoleName());
            vo.setDescription(role.getDescription());
            vo.setIsBuiltin(role.getIsBuiltin());
            vo.setSortOrder(role.getSortOrder());
            vo.setStatus(role.getStatus());
            vo.setCreatedAt(role.getCreatedAt());
            vo.setUpdatedAt(role.getUpdatedAt());

            // Count permissions
            Long permCount = rolePermissionMapper.selectCount(
                    new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, role.getId()));
            vo.setPermCount(permCount.intValue());

            // Count users
            Long userCount = employeeRoleMapper.selectCount(
                    new LambdaQueryWrapper<SysEmployeeRole>().eq(SysEmployeeRole::getRoleId, role.getId()));
            vo.setUserCount(userCount.intValue());

            return vo;
        }).collect(Collectors.toList());

        return R.ok(voList);
    }

    @GetMapping("/{id}")
    @RequiresPerm("role:view")
    public R<SysRole> detail(@PathVariable Long id) {
        return R.ok(roleMapper.selectById(id));
    }

    @PostMapping
    @RequiresPerm("role:create")
    @OperationLog(action = "create", target = "role")
    public R<Void> create(@Valid @RequestBody RoleCreateDTO dto) {
        // Check roleCode uniqueness
        SysRole existing = roleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, dto.getRoleCode()));
        if (existing != null) {
            throw BusinessException.param("角色编码已存在");
        }

        SysRole role = new SysRole();
        role.setRoleCode(dto.getRoleCode());
        role.setRoleName(dto.getRoleName());
        role.setDescription(dto.getDescription());
        role.setIsBuiltin(0);
        role.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        role.setStatus(1);
        roleMapper.insert(role);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequiresPerm("role:update")
    @OperationLog(action = "update", target = "role", recordDiff = true)
    public R<Void> update(@PathVariable Long id, @RequestBody RoleUpdateDTO dto) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw BusinessException.param("角色不存在");
        }

        SysRole update = new SysRole();
        update.setId(id);
        if (dto.getRoleName() != null) update.setRoleName(dto.getRoleName());
        if (dto.getDescription() != null) update.setDescription(dto.getDescription());
        if (dto.getSortOrder() != null) update.setSortOrder(dto.getSortOrder());
        if (dto.getStatus() != null) update.setStatus(dto.getStatus());
        roleMapper.updateById(update);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("role:delete")
    @OperationLog(action = "delete", target = "role")
    public R<Void> delete(@PathVariable Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw BusinessException.param("角色不存在");
        }
        if (role.getIsBuiltin() == 1) {
            throw BusinessException.biz(2002, "内置角色不可删除");
        }
        // Check if any user is assigned this role
        Long userCount = employeeRoleMapper.selectCount(
                new LambdaQueryWrapper<SysEmployeeRole>().eq(SysEmployeeRole::getRoleId, id));
        if (userCount > 0) {
            throw BusinessException.biz(2003, "该角色下有 " + userCount + " 个用户，无法删除");
        }
        roleMapper.deleteById(id);
        // Clean up role-permission
        rolePermissionMapper.delete(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, id));
        return R.ok();
    }
}
