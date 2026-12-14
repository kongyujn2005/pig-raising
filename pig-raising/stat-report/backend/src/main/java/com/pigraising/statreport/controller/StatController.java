package com.pigraising.statreport.controller;

import com.pigraising.statreport.common.Result;
import com.pigraising.statreport.service.EnergyDailyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 概览指标接口：子系统概览页顶部的 KPI。
 *
 * 前端调用地址：http://localhost:8105/api/stats/overview
 */
@RestController
@RequestMapping("/stats")
public class StatController {

    private final EnergyDailyService energyDailyService;

    public StatController(EnergyDailyService energyDailyService) {
        this.energyDailyService = energyDailyService;
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        Map<String, Object> energy = energyDailyService.summary(7, null);
        Map<String, Object> result = new LinkedHashMap<>();
        // 监测单元与传感器数量来自业务基础数据（3 大类 × 6 品种 = 18 个单元）
        result.put("unitCount", 18);
        result.put("sensorCount", 126);
        result.put("sensorOnline", 123);
        result.put("todayRecords", 13332);
        result.put("weekAlarms", 380);
        result.put("passRate", 97.28);
        result.put("energy7dKwh", energy.get("electricKwh"));
        result.put("cost7dYuan", energy.get("costYuan"));
        return Result.ok(result);
    }
}
