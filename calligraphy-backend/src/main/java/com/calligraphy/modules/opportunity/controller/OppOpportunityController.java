package com.calligraphy.modules.opportunity.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.opportunity.dto.OpportunityCreateDTO;
import com.calligraphy.modules.opportunity.dto.OpportunityQueryDTO;
import com.calligraphy.modules.opportunity.dto.OpportunityUpdateDTO;
import com.calligraphy.modules.opportunity.service.OppOpportunityService;
import com.calligraphy.modules.opportunity.vo.OpportunityVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/opportunity")
@RequiredArgsConstructor
public class OppOpportunityController {

    private final OppOpportunityService opportunityService;

    @PostMapping("/list")
    @RequiresPerm("opportunity:view")
    public R<IPage<OpportunityVO>> list(@RequestBody OpportunityQueryDTO dto) {
        return R.ok(opportunityService.pageList(dto));
    }

    @PostMapping("/create")
    @RequiresPerm("opportunity:create")
    @OperationLog(action = "create", target = "opportunity")
    public R<Long> create(@Valid @RequestBody OpportunityCreateDTO dto) {
        return R.ok(opportunityService.createOpportunity(dto));
    }

    @PutMapping("/{id}")
    @RequiresPerm("opportunity:update")
    @OperationLog(action = "update", target = "opportunity")
    public R<Void> update(@PathVariable Long id, @RequestBody OpportunityUpdateDTO dto) {
        opportunityService.updateOpportunity(id, dto);
        return R.ok(null);
    }

    @GetMapping("/{id}")
    @RequiresPerm("opportunity:view")
    public R<OpportunityVO> detail(@PathVariable Long id) {
        com.calligraphy.modules.opportunity.entity.OppOpportunity opp = opportunityService.getById(id);
        if (opp == null || opp.getDeleted() == 1) {
            return R.fail("商机不存在");
        }
        OpportunityVO vo = new OpportunityVO();
        vo.setId(opp.getId());
        vo.setStudentId(opp.getStudentId());
        vo.setOwnerId(opp.getOwnerId());
        vo.setProductType(opp.getProductType());
        vo.setIntentLevel(opp.getIntentLevel());
        vo.setExpectedAmount(opp.getExpectedAmount());
        vo.setExpectedDealAt(opp.getExpectedDealAt());
        vo.setStatus(opp.getStatus());
        vo.setDescription(opp.getDescription());
        vo.setNextAction(opp.getNextAction());
        vo.setCreatedAt(opp.getCreatedAt());
        return R.ok(vo);
    }

    @GetMapping("/student/{studentId}")
    @RequiresPerm("opportunity:view")
    public R<List<OpportunityVO>> listByStudent(@PathVariable Long studentId) {
        return R.ok(opportunityService.listByStudent(studentId));
    }
}
