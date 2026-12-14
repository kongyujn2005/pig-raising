package com.pigraising.statreport.controller;

import com.pigraising.statreport.common.Result;
import com.pigraising.statreport.entity.EnergyDaily;
import com.pigraising.statreport.service.EnergyDailyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 能耗统计接口（对应「能耗统计」模块）。
 *
 * 前端调用地址：http://localhost:8105/api/energy/daily?days=7&category=livestock
 */
@RestController
@RequestMapping("/energy")
public class EnergyController {

    private final EnergyDailyService energyDailyService;

    public EnergyController(EnergyDailyService energyDailyService) {
        this.energyDailyService = energyDailyService;
    }

    /** 能耗明细：最近 days 天，按分类过滤 */
    @GetMapping("/daily")
    public Result<List<EnergyDaily>> daily(@RequestParam(defaultValue = "7") int days,
                                           @RequestParam(required = false) String category) {
        return Result.ok(energyDailyService.recent(days, category));
    }

    /** 能耗汇总：总用电、总用水、总费用与分项合计 */
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(@RequestParam(defaultValue = "7") int days,
                                               @RequestParam(required = false) String category) {
        return Result.ok(energyDailyService.summary(days, category));
    }
}
