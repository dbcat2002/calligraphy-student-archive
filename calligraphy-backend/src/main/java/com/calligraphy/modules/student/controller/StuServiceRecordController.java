package com.calligraphy.modules.student.controller;

import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.student.dto.ServiceRecordCreateDTO;
import com.calligraphy.modules.student.service.StuServiceRecordService;
import com.calligraphy.modules.student.vo.ServiceRecordVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/student/{studentId}/service-records")
@RequiredArgsConstructor
public class StuServiceRecordController {

    private final StuServiceRecordService serviceRecordService;

    @GetMapping
    @RequiresPerm("student:view")
    public R<List<ServiceRecordVO>> list(@PathVariable Long studentId) {
        return R.ok(serviceRecordService.listByStudent(studentId));
    }

    @PostMapping
    @RequiresPerm("student:update")
    @OperationLog(action = "create_service_record", target = "student")
    public R<Long> create(@PathVariable Long studentId, @Valid @RequestBody ServiceRecordCreateDTO dto) {
        dto.setStudentId(studentId);
        return R.ok(serviceRecordService.create(dto));
    }

    @PutMapping("/{id}")
    @RequiresPerm("student:update")
    @OperationLog(action = "update_service_record", target = "student")
    public R<Void> update(@PathVariable Long studentId, @PathVariable Long id, @RequestBody ServiceRecordCreateDTO dto) {
        dto.setStudentId(studentId);
        serviceRecordService.update(id, dto);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("student:update")
    @OperationLog(action = "delete_service_record", target = "student")
    public R<Void> delete(@PathVariable Long studentId, @PathVariable Long id) {
        serviceRecordService.delete(id);
        return R.ok();
    }
}
