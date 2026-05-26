package com.calligraphy.modules.system.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.system.dto.EmployeeCreateDTO;
import com.calligraphy.modules.system.dto.EmployeeQueryDTO;
import com.calligraphy.modules.system.dto.EmployeeUpdateDTO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.entity.SysEmployeeRole;
import com.calligraphy.modules.system.mapper.SysEmployeeRoleMapper;
import com.calligraphy.modules.system.service.SysEmployeeService;
import com.calligraphy.modules.system.vo.EmployeeVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/system/employee")
@RequiredArgsConstructor
public class SysEmployeeController {

    private final SysEmployeeService employeeService;
    private final SysEmployeeRoleMapper employeeRoleMapper;

    @GetMapping("/list")
    @RequiresPerm("employee:view")
    public R<IPage<EmployeeVO>> list(EmployeeQueryDTO dto) {
        return R.ok(employeeService.pageList(dto));
    }

    @GetMapping("/{id}")
    @RequiresPerm("employee:view")
    public R<EmployeeVO> detail(@PathVariable Long id) {
        return R.ok(employeeService.getDetail(id));
    }

    @PostMapping
    @RequiresPerm("employee:create")
    @OperationLog(action = "create", target = "employee")
    public R<Void> create(@Valid @RequestBody EmployeeCreateDTO dto) {
        // Check username uniqueness
        SysEmployee existing = employeeService.getByUsername(dto.getUsername());
        if (existing != null) {
            throw BusinessException.param("账号已存在");
        }

        SysEmployee emp = new SysEmployee();
        emp.setUsername(dto.getUsername());
        emp.setPassword(BCrypt.hashpw("123456", BCrypt.gensalt()));
        emp.setRealName(dto.getRealName());
        emp.setPhone(dto.getPhone());
        emp.setEmail(dto.getEmail());
        emp.setRemark(dto.getRemark());
        emp.setTeamId(dto.getTeamId());
        emp.setPrimaryRoleId(dto.getPrimaryRoleId());
        emp.setStatus(1);
        employeeService.save(emp);

        // Insert employee-role
        SysEmployeeRole er = new SysEmployeeRole();
        er.setEmployeeId(emp.getId());
        er.setRoleId(dto.getPrimaryRoleId());
        er.setIsPrimary(1);
        employeeRoleMapper.insert(er);

        return R.ok();
    }

    @PutMapping("/{id}")
    @RequiresPerm("employee:update")
    @OperationLog(action = "update", target = "employee", recordDiff = true)
    public R<Void> update(@PathVariable Long id, @RequestBody EmployeeUpdateDTO dto) {
        SysEmployee emp = employeeService.getById(id);
        if (emp == null) {
            throw BusinessException.param("员工不存在");
        }

        SysEmployee update = new SysEmployee();
        update.setId(id);
        if (dto.getRealName() != null) update.setRealName(dto.getRealName());
        if (dto.getPhone() != null) update.setPhone(dto.getPhone());
        if (dto.getEmail() != null) update.setEmail(dto.getEmail());
        if (dto.getRemark() != null) update.setRemark(dto.getRemark());
        if (dto.getTeamId() != null) update.setTeamId(dto.getTeamId());
        if (dto.getPrimaryRoleId() != null) {
            update.setPrimaryRoleId(dto.getPrimaryRoleId());
            // Update primary role in employee_role
            SysEmployeeRole oldPrimary = employeeRoleMapper.selectOne(
                    new LambdaQueryWrapper<SysEmployeeRole>()
                            .eq(SysEmployeeRole::getEmployeeId, id)
                            .eq(SysEmployeeRole::getIsPrimary, 1));
            if (oldPrimary != null) {
                employeeRoleMapper.deleteById(oldPrimary.getId());
            }
            SysEmployeeRole newPrimary = new SysEmployeeRole();
            newPrimary.setEmployeeId(id);
            newPrimary.setRoleId(dto.getPrimaryRoleId());
            newPrimary.setIsPrimary(1);
            employeeRoleMapper.insert(newPrimary);
        }
        employeeService.updateById(update);
        return R.ok();
    }

    @PutMapping("/{id}/status")
    @RequiresPerm("employee:disable")
    @OperationLog(action = "disable", target = "employee")
    public R<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        SysEmployee emp = employeeService.getById(id);
        if (emp == null) {
            throw BusinessException.param("员工不存在");
        }
        if (status == 0) {
            // Disable: kick out session
            try {
                StpUtil.kickout(id);
            } catch (Exception ignored) {}
        }
        SysEmployee update = new SysEmployee();
        update.setId(id);
        update.setStatus(status);
        employeeService.updateById(update);
        return R.ok();
    }

    @PutMapping("/{id}/reset-password")
    @RequiresPerm("employee:disable")
    @OperationLog(action = "reset_password", target = "employee")
    public R<Void> resetPassword(@PathVariable Long id) {
        SysEmployee emp = employeeService.getById(id);
        if (emp == null) {
            throw BusinessException.param("员工不存在");
        }
        SysEmployee update = new SysEmployee();
        update.setId(id);
        update.setPassword(BCrypt.hashpw("123456", BCrypt.gensalt()));
        employeeService.updateById(update);
        return R.ok();
    }
}
