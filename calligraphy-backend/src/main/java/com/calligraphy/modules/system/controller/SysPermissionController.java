package com.calligraphy.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.system.dto.RolePermAssignDTO;
import com.calligraphy.modules.system.entity.SysPermission;
import com.calligraphy.modules.system.entity.SysRolePermission;
import com.calligraphy.modules.system.mapper.SysPermissionMapper;
import com.calligraphy.modules.system.mapper.SysRolePermissionMapper;
import com.calligraphy.modules.system.vo.PermTreeNodeVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/system/permission")
@RequiredArgsConstructor
public class SysPermissionController {

    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;

    @GetMapping("/tree")
    @RequiresPerm("permission:assign")
    public R<List<PermTreeNodeVO>> tree() {
        List<SysPermission> allPerms = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>().orderByAsc(SysPermission::getSortOrder));

        // Build tree: group by module, then build parentId tree within each module
        Map<String, List<SysPermission>> moduleGroups = allPerms.stream()
                .collect(Collectors.groupingBy(SysPermission::getModule, LinkedHashMap::new, Collectors.toList()));

        List<PermTreeNodeVO> tree = new ArrayList<>();
        for (Map.Entry<String, List<SysPermission>> entry : moduleGroups.entrySet()) {
            PermTreeNodeVO moduleNode = new PermTreeNodeVO();
            moduleNode.setPermCode(entry.getKey());
            moduleNode.setPermName(entry.getKey() + "模块");
            moduleNode.setModule(entry.getKey());
            moduleNode.setType("module");

            List<PermTreeNodeVO> children = buildChildren(entry.getValue(), null);
            moduleNode.setChildren(children);
            tree.add(moduleNode);
        }
        return R.ok(tree);
    }

    @GetMapping("/role/{roleId}")
    @RequiresPerm("permission:assign")
    public R<List<Long>> rolePerms(@PathVariable Long roleId) {
        List<SysRolePermission> rpList = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId));
        List<Long> permIds = rpList.stream().map(SysRolePermission::getPermissionId).collect(Collectors.toList());
        return R.ok(permIds);
    }

    @PostMapping("/assign")
    @RequiresPerm("permission:assign")
    @OperationLog(action = "assign_perm", target = "role", recordDiff = true)
    @Transactional(rollbackFor = Exception.class)
    public R<Void> assign(@Valid @RequestBody RolePermAssignDTO dto) {
        Long roleId = dto.getRoleId();
        List<Long> newPermIds = dto.getPermIds() != null ? dto.getPermIds() : new ArrayList<>();

        // Get before data
        List<SysRolePermission> oldRpList = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId));
        List<Long> oldPermIds = oldRpList.stream().map(SysRolePermission::getPermissionId).collect(Collectors.toList());

        // Delete old
        rolePermissionMapper.delete(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId));

        // Insert new
        for (Long permId : newPermIds) {
            SysRolePermission rp = new SysRolePermission();
            rp.setRoleId(roleId);
            rp.setPermissionId(permId);
            rolePermissionMapper.insert(rp);
        }

        return R.ok();
    }

    private List<PermTreeNodeVO> buildChildren(List<SysPermission> perms, Long parentId) {
        return perms.stream()
                .filter(p -> (parentId == null && p.getParentId() == null) || (parentId != null && parentId.equals(p.getParentId())))
                .map(p -> {
                    PermTreeNodeVO node = new PermTreeNodeVO();
                    node.setId(p.getId());
                    node.setPermCode(p.getPermCode());
                    node.setPermName(p.getPermName());
                    node.setModule(p.getModule());
                    node.setAction(p.getAction());
                    node.setType(p.getType());
                    node.setParentId(p.getParentId());
                    node.setSortOrder(p.getSortOrder());
                    node.setDescription(p.getDescription());
                    List<PermTreeNodeVO> children = buildChildren(perms, p.getId());
                    if (!children.isEmpty()) {
                        node.setChildren(children);
                    }
                    return node;
                })
                .collect(Collectors.toList());
    }
}
