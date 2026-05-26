package com.calligraphy.modules.student.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.student.dto.TransferCreateDTO;
import com.calligraphy.modules.student.service.StuTransferService;
import com.calligraphy.modules.student.vo.TransferVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/transfer")
@RequiredArgsConstructor
public class StuTransferController {

    private final StuTransferService transferService;

    @PostMapping("/draft/create")
    @RequiresPerm("transfer:create")
    @OperationLog(action = "create", target = "transfer")
    public R<Long> createDraft(@Valid @RequestBody TransferCreateDTO dto) {
        Long id = transferService.createDraft(dto);
        return R.ok(id);
    }

    @PutMapping("/{id}/draft")
    @RequiresPerm("transfer:create")
    public R<Void> updateDraft(@PathVariable Long id, @RequestBody TransferCreateDTO dto) {
        transferService.updateDraft(id, dto);
        return R.ok();
    }

    @PostMapping("/{id}/submit")
    @RequiresPerm("transfer:create")
    @OperationLog(action = "submit", target = "transfer")
    public R<Void> submit(@PathVariable Long id) {
        transferService.submit(id);
        return R.ok();
    }

    @PostMapping("/{id}/accept")
    @RequiresPerm("transfer:accept")
    @OperationLog(action = "accept", target = "transfer")
    public R<Void> accept(@PathVariable Long id) {
        transferService.accept(id);
        return R.ok();
    }

    @PostMapping("/{id}/reject")
    @RequiresPerm("transfer:accept")
    @OperationLog(action = "reject", target = "transfer")
    public R<Void> reject(@PathVariable Long id, @RequestBody Map<String, String> body) {
        transferService.reject(id, body.get("reason"));
        return R.ok();
    }

    @PostMapping("/{id}/cancel")
    @RequiresPerm("transfer:create")
    @OperationLog(action = "cancel", target = "transfer")
    public R<Void> cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : null;
        transferService.cancel(id, reason);
        return R.ok();
    }

    @PostMapping("/{id}/supervisor-assign")
    @RequiresPerm("transfer:accept")
    @OperationLog(action = "supervisor_assign", target = "transfer")
    public R<Void> supervisorAssign(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        transferService.supervisorAssign(id, body.get("ownerId"));
        return R.ok();
    }

    @PostMapping("/admin-force")
    @RequiresPerm("transfer:admin_force")
    @OperationLog(action = "admin_force", target = "transfer")
    public R<Long> adminForce(@RequestBody TransferCreateDTO dto) {
        Long id = transferService.adminForce(dto);
        return R.ok(id);
    }

    @GetMapping("/{id}")
    @RequiresPerm("transfer:view")
    public R<TransferVO> detail(@PathVariable Long id) {
        return R.ok(transferService.getDetail(id));
    }

    @GetMapping("/list")
    @RequiresPerm("transfer:view")
    public R<IPage<TransferVO>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String transferType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long initiatorId,
            @RequestParam(required = false) Long toOwnerId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return R.ok(transferService.pageList(status, transferType, keyword, initiatorId, toOwnerId, pageNum, pageSize));
    }

    @GetMapping("/my-pending")
    @RequiresPerm("transfer:view")
    public R<IPage<TransferVO>> myPending(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return R.ok(transferService.myPending(pageNum, pageSize));
    }

    @GetMapping("/my-initiated")
    @RequiresPerm("transfer:view")
    public R<IPage<TransferVO>> myInitiated(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return R.ok(transferService.myInitiated(pageNum, pageSize));
    }

    @GetMapping("/student/{studentId}/history")
    @RequiresPerm("transfer:view")
    public R<List<TransferVO>> studentHistory(@PathVariable Long studentId) {
        return R.ok(transferService.getStudentTransferHistory(studentId));
    }
}
