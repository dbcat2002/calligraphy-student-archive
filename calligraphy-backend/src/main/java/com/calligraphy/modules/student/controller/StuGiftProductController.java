package com.calligraphy.modules.student.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.student.entity.StuGiftProduct;
import com.calligraphy.modules.student.service.StuGiftProductService;
import com.calligraphy.modules.student.vo.GiftProductVO;
import com.calligraphy.security.StudentPermissionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/student/{studentId}/gifts")
@RequiredArgsConstructor
public class StuGiftProductController {

    private final StuGiftProductService giftProductService;
    private final StudentPermissionChecker permissionChecker;

    @GetMapping
    @RequiresPerm("student:view")
    public R<List<GiftProductVO>> list(@PathVariable Long studentId) {
        return R.ok(giftProductService.listByStudent(studentId));
    }

    @PostMapping
    @RequiresPerm("student:update")
    @OperationLog(action = "create_gift", target = "student")
    public R<Long> create(@PathVariable Long studentId, @RequestBody StuGiftProduct gift) {
        permissionChecker.assertCanEdit(StpUtil.getLoginIdAsLong(), studentId);
        gift.setStudentId(studentId);
        gift.setGrantedBy(StpUtil.getLoginIdAsLong());
        if (gift.getGiftDate() == null) gift.setGiftDate(LocalDate.now());
        if (gift.getStatus() == null) gift.setStatus("active");
        return R.ok(giftProductService.create(gift));
    }

    @PutMapping("/{id}")
    @RequiresPerm("student:update")
    @OperationLog(action = "update_gift", target = "student")
    public R<Void> update(@PathVariable Long studentId, @PathVariable Long id, @RequestBody StuGiftProduct gift) {
        permissionChecker.assertCanEdit(StpUtil.getLoginIdAsLong(), studentId);
        giftProductService.update(id, gift);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("student:update")
    @OperationLog(action = "delete_gift", target = "student")
    public R<Void> delete(@PathVariable Long studentId, @PathVariable Long id) {
        permissionChecker.assertCanEdit(StpUtil.getLoginIdAsLong(), studentId);
        giftProductService.delete(id);
        return R.ok();
    }
}
