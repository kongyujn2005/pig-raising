package com.pigraising.envmonitor.controller;

import com.pigraising.envmonitor.common.Result;
import com.pigraising.envmonitor.dto.PageResult;
import com.pigraising.envmonitor.dto.RealtimeMetric;
import com.pigraising.envmonitor.entity.EnvData;
import com.pigraising.envmonitor.service.EnvDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 环境数据：实时指标、最新记录、历史分页
 */
@RestController
@RequestMapping("/data")
@RequiredArgsConstructor
public class EnvDataController {

    private final EnvDataService envDataService;

    /**
     * 实时指标卡片数据
     */
    @GetMapping("/realtime")
    public Result<List<RealtimeMetric>> realtime() {
        return Result.success(envDataService.realtimeMetrics());
    }

    /**
     * 最新上报记录
     */
    @GetMapping("/realtime/rows")
    public Result<List<EnvData>> realtimeRows() {
        return Result.success(envDataService.realtimeRows());
    }

    /**
     * 历史数据分页：时间格式 yyyy-MM-dd HH:mm:ss
     */
    @GetMapping("/history")
    public Result<PageResult<EnvData>> history(
            @RequestParam(required = false) String sensorCode,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime beginTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(envDataService.history(sensorCode, beginTime, endTime, pageNum, pageSize));
    }
}
