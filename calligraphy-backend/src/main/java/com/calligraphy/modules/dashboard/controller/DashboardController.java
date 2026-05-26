package com.calligraphy.modules.dashboard.controller;

import com.calligraphy.common.result.R;
import com.calligraphy.modules.dashboard.dto.DashboardVO;
import com.calligraphy.modules.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public R<DashboardVO> getDashboard() {
        return R.ok(dashboardService.getDashboard());
    }

    @GetMapping("/badges")
    public R<java.util.Map<String, Integer>> getBadges() {
        return R.ok(dashboardService.getBadges());
    }
}
