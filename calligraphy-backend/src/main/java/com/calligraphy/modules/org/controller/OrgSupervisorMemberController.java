package com.calligraphy.modules.org.controller;

import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.org.dto.SupervisorAssignDTO;
import com.calligraphy.modules.org.dto.SupervisorChangeDTO;
import com.calligraphy.modules.org.service.OrgSupervisorMemberService;
import com.calligraphy.modules.org.vo.SupervisorHistoryVO;
import com.calligraphy.modules.org.vo.SupervisorRelationVO;
import com.calligraphy.modules.org.vo.SupervisorTreeVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/org/supervisor")
@RequiredArgsConstructor
public class OrgSupervisorMemberController {

    private final OrgSupervisorMemberService supervisorMemberService;

    @GetMapping("/tree")
    @RequiresPerm("supervisor:view")
    public R<List<SupervisorTreeVO>> tree() {
        return R.ok(supervisorMemberService.getTree());
    }

    @GetMapping("/list")
    @RequiresPerm("supervisor:view")
    public R<List<SupervisorRelationVO>> list(@RequestParam(required = false) String status) {
        return R.ok(supervisorMemberService.getRelationList(status));
    }

    @GetMapping("/history")
    @RequiresPerm("supervisor:view")
    public R<List<SupervisorHistoryVO>> history() {
        return R.ok(supervisorMemberService.getHistory());
    }

    @PostMapping("/assign")
    @RequiresPerm("supervisor:assign")
    @OperationLog(action = "assign_supervisor", target = "supervisor_member")
    public R<Void> assign(@Valid @RequestBody SupervisorAssignDTO dto) {
        supervisorMemberService.assignSupervisor(dto);
        return R.ok();
    }

    @PutMapping("/change")
    @RequiresPerm("supervisor:change")
    @OperationLog(action = "change_supervisor", target = "supervisor_member", recordDiff = true)
    public R<Void> change(@Valid @RequestBody SupervisorChangeDTO dto) {
        supervisorMemberService.changeSupervisor(dto);
        return R.ok();
    }

    @PutMapping("/{id}/close")
    @RequiresPerm("supervisor:close")
    @OperationLog(action = "close_supervisor", target = "supervisor_member")
    public R<Void> close(@PathVariable Long id) {
        supervisorMemberService.closeRelation(id);
        return R.ok();
    }
}
