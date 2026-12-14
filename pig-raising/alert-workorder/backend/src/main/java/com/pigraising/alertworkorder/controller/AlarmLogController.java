package com.pigraising.alertworkorder.controller;

import com.pigraising.alertworkorder.common.Result;
import com.pigraising.alertworkorder.dto.AlarmJudgeHit;
import com.pigraising.alertworkorder.dto.PageResult;
import com.pigraising.alertworkorder.entity.AlarmLog;
import com.pigraising.alertworkorder.service.AlarmJudgeService;
import com.pigraising.alertworkorder.service.AlarmLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 告警日志与异常预警判定
 */
@RestController
@RequestMapping("/alarm")
@RequiredArgsConstructor
public class AlarmLogController {

    private final AlarmLogService alarmLogService;
    private final AlarmJudgeService alarmJudgeService;

    /**
     * 告警日志分页：时间格式 yyyy-MM-dd HH:mm:ss，后两个参数可省略
     */
    @GetMapping("/logs")
    public Result<PageResult<AlarmLog>> logs(
            @RequestParam(required = false) String level,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime beginTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(alarmLogService.page(level, beginTime, endTime, pageNum, pageSize));
    }

    /**
     * 执行一次判定，返回命中的规则列表（只读，不落库）
     */
    @GetMapping("/judge")
    public Result<List<AlarmJudgeHit>> judge() {
        return Result.success(alarmJudgeService.judge());
    }
}
