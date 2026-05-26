package com.calligraphy.modules.org.controller;

import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.org.dto.TeamCreateDTO;
import com.calligraphy.modules.org.dto.TeamUpdateDTO;
import com.calligraphy.modules.org.service.OrgTeamService;
import com.calligraphy.modules.org.vo.TeamVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/org/team")
@RequiredArgsConstructor
public class OrgTeamController {

    private final OrgTeamService teamService;

    @GetMapping("/list")
    @RequiresPerm("team:view")
    public R<List<TeamVO>> list() {
        return R.ok(teamService.listWithStats());
    }

    @GetMapping("/{id}")
    @RequiresPerm("team:view")
    public R<TeamVO> detail(@PathVariable Long id) {
        return R.ok(teamService.getDetail(id));
    }

    @PostMapping
    @RequiresPerm("team:create")
    @OperationLog(action = "create", target = "team")
    public R<Void> create(@Valid @RequestBody TeamCreateDTO dto) {
        teamService.createTeam(dto);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequiresPerm("team:update")
    @OperationLog(action = "update", target = "team", recordDiff = true)
    public R<Void> update(@PathVariable Long id, @RequestBody TeamUpdateDTO dto) {
        teamService.updateTeam(id, dto);
        return R.ok();
    }

    @PutMapping("/{id}/status")
    @RequiresPerm("team:update")
    @OperationLog(action = "toggle_status", target = "team")
    public R<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        TeamUpdateDTO dto = new TeamUpdateDTO();
        dto.setStatus(status);
        teamService.updateTeam(id, dto);
        return R.ok();
    }

    @GetMapping("/{id}/members")
    @RequiresPerm("team:view")
    public R<List<SysEmployee>> members(@PathVariable Long id) {
        return R.ok(teamService.getTeamMembers(id));
    }
}
