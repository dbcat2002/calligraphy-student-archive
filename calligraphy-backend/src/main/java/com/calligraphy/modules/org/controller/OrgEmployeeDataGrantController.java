package com.calligraphy.modules.org.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.org.dto.DataGrantCreateDTO;
import com.calligraphy.modules.org.dto.DataGrantQueryDTO;
import com.calligraphy.modules.org.service.OrgEmployeeDataGrantService;
import com.calligraphy.modules.org.vo.DataGrantVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/org/grant")
@RequiredArgsConstructor
public class OrgEmployeeDataGrantController {

    private final OrgEmployeeDataGrantService grantService;

    @GetMapping("/list")
    @RequiresPerm("grant:view")
    public R<IPage<DataGrantVO>> list(DataGrantQueryDTO dto) {
        return R.ok(grantService.pageList(dto));
    }

    @GetMapping("/{id}")
    @RequiresPerm("grant:view")
    public R<DataGrantVO> detail(@PathVariable Long id) {
        return R.ok(grantService.getDetail(id));
    }

    @PostMapping
    @RequiresPerm("grant:create")
    @OperationLog(action = "create_grant", target = "data_grant")
    public R<Void> create(@Valid @RequestBody DataGrantCreateDTO dto) {
        grantService.createGrant(dto);
        return R.ok();
    }

    @PutMapping("/{id}/revoke")
    @RequiresPerm("grant:revoke")
    @OperationLog(action = "revoke_grant", target = "data_grant")
    public R<Void> revoke(@PathVariable Long id) {
        grantService.revokeGrant(id);
        return R.ok();
    }
}
