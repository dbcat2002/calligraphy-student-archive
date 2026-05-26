package com.calligraphy.modules.log.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.log.dto.LogLoginQueryDTO;
import com.calligraphy.modules.log.service.LogLoginService;
import com.calligraphy.modules.log.vo.LogLoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/log/login")
@RequiredArgsConstructor
public class LogLoginController {

    private final LogLoginService logLoginService;

    @PostMapping("/list")
    @RequiresPerm("log:view_self")
    public R<IPage<LogLoginVO>> list(@RequestBody LogLoginQueryDTO dto) {
        return R.ok(logLoginService.pageList(dto));
    }
}
