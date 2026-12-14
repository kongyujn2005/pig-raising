package com.smartfarm.warning.controller;

import com.smartfarm.warning.common.Result;
import com.smartfarm.warning.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 运行总览统计
 */
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.success(dashboardService.overview());
    }

    @GetMapping("/alarm-trend")
    public Result<List<Map<String, Object>>> alarmTrend(@RequestParam(defaultValue = "7") int days) {
        return Result.success(dashboardService.alarmTrend(days));
    }

    @GetMapping("/level-distribution")
    public Result<List<Map<String, Object>>> levelDistribution(@RequestParam(defaultValue = "7") int days) {
        return Result.success(dashboardService.levelDistribution(days));
    }

    @GetMapping("/order-status")
    public Result<List<Map<String, Object>>> orderStatus() {
        return Result.success(dashboardService.orderStatus());
    }

    @GetMapping("/barn-ranking")
    public Result<List<Map<String, Object>>> barnRanking(@RequestParam(defaultValue = "7") int days) {
        return Result.success(dashboardService.barnRanking(days));
    }

    @GetMapping("/recent")
    public Result<Map<String, Object>> recent() {
        return Result.success(dashboardService.recent());
    }
}
