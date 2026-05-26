package com.calligraphy.modules.student.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.DataScope;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.student.dto.BatchAssignDTO;
import com.calligraphy.modules.student.dto.StudentCreateDTO;
import com.calligraphy.modules.student.dto.StudentQueryDTO;
import com.calligraphy.modules.student.dto.StudentUpdateDTO;
import com.calligraphy.modules.student.service.StuStudentService;
import com.calligraphy.modules.student.vo.*;
import com.calligraphy.security.StudentPermissionChecker;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/student")
@RequiredArgsConstructor
public class StuStudentController {

    private final StuStudentService studentService;
    private final StudentPermissionChecker permissionChecker;

    @GetMapping("/list")
    @RequiresPerm("student:view")
    @DataScope(type = "STUDENT")
    public R<IPage<StudentListVO>> list(StudentQueryDTO dto) {
        return R.ok(studentService.pageList(dto));
    }

    @GetMapping("/{id}")
    @RequiresPerm("student:view")
    public R<StudentDetailVO> detail(@PathVariable Long id) {
        return R.ok(studentService.getDetail(id));
    }

    @PostMapping
    @RequiresPerm("student:create")
    @OperationLog(action = "create", target = "student")
    public R<Long> create(@Valid @RequestBody StudentCreateDTO dto) {
        Long id = studentService.createStudent(dto);
        return R.ok(id);
    }

    @PutMapping("/{id}")
    @RequiresPerm("student:update")
    @OperationLog(action = "update", target = "student", recordDiff = true)
    public R<Void> update(@PathVariable Long id, @RequestBody StudentUpdateDTO dto) {
        permissionChecker.assertCanEdit(StpUtil.getLoginIdAsLong(), id);
        studentService.updateStudent(id, dto);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("student:delete")
    @OperationLog(action = "delete", target = "student")
    public R<Void> delete(@PathVariable Long id) {
        permissionChecker.assertCanEdit(StpUtil.getLoginIdAsLong(), id);
        studentService.deleteStudent(id);
        return R.ok();
    }

    @GetMapping("/{id}/growth")
    @RequiresPerm("student:view")
    public R<StudentGrowthVO> growth(@PathVariable Long id) {
        permissionChecker.assertCanView(StpUtil.getLoginIdAsLong(), id);
        return R.ok(studentService.getGrowth(id));
    }

    @GetMapping("/{id}/owner-history")
    @RequiresPerm("student:view")
    public R<List<OwnerHistoryVO>> ownerHistory(@PathVariable Long id) {
        permissionChecker.assertCanView(StpUtil.getLoginIdAsLong(), id);
        return R.ok(studentService.getOwnerHistory(id));
    }

    @GetMapping("/{id}/stage-history")
    @RequiresPerm("student:view")
    public R<List<StageHistoryVO>> stageHistory(@PathVariable Long id) {
        permissionChecker.assertCanView(StpUtil.getLoginIdAsLong(), id);
        return R.ok(studentService.getStageHistory(id));
    }

    @GetMapping("/{id}/lifecycle")
    @RequiresPerm("student:view")
    public R<List<LifecycleEventVO>> lifecycle(@PathVariable Long id) {
        permissionChecker.assertCanView(StpUtil.getLoginIdAsLong(), id);
        return R.ok(studentService.getLifecycleEvents(id));
    }

    @PostMapping("/unassigned/assign")
    @RequiresPerm("student:update")
    @OperationLog(action = "assign", target = "student")
    public R<Void> batchAssign(@RequestBody BatchAssignDTO dto) {
        studentService.batchAssign(dto.getStudentIds(), dto.getOwnerId());
        return R.ok();
    }
}
