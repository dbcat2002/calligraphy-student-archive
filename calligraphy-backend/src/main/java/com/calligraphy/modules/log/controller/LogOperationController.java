package com.calligraphy.modules.log.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.log.dto.LogOperationQueryDTO;
import com.calligraphy.modules.log.service.LogOperationService;
import com.calligraphy.modules.log.vo.LogOperationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/log/operation")
@RequiredArgsConstructor
public class LogOperationController {

    private final LogOperationService logOperationService;

    @PostMapping("/list")
    @RequiresPerm("log:view_self")
    public R<IPage<LogOperationVO>> list(@RequestBody LogOperationQueryDTO dto) {
        return R.ok(logOperationService.pageList(dto));
    }

    @GetMapping("/{id}")
    @RequiresPerm("log:view_self")
    public R<LogOperationVO> detail(@PathVariable Long id) {
        return R.ok(logOperationService.getDetail(id));
    }

    @PostMapping("/by-student/{studentId}")
    @RequiresPerm("log:view_self")
    public R<List<LogOperationVO>> byStudent(@PathVariable Long studentId) {
        return R.ok(logOperationService.listByStudent(studentId));
    }
}
