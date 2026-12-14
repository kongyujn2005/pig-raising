package com.smartfarm.warning.controller;

import com.smartfarm.warning.common.PageResult;
import com.smartfarm.warning.common.Result;
import com.smartfarm.warning.dto.CreateOrderDTO;
import com.smartfarm.warning.dto.IgnoreDTO;
import com.smartfarm.warning.entity.AlarmRecord;
import com.smartfarm.warning.entity.WorkOrder;
import com.smartfarm.warning.service.AlarmService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 告警中心：告警日志记录、忽略、转工单
 */
@RestController
@RequestMapping("/alarms")
@RequiredArgsConstructor
public class AlarmController {

    private final AlarmService alarmService;

    @GetMapping
    public Result<PageResult<AlarmRecord>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long barnId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        return Result.success(alarmService.page(page, size, level, status, barnId, keyword, startTime, endTime));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(alarmService.detail(id));
    }

    @PostMapping("/{id}/ignore")
    public Result<AlarmRecord> ignore(@PathVariable Long id,
                                      @RequestBody(required = false) IgnoreDTO dto) {
        return Result.success(alarmService.ignore(id, dto == null ? new IgnoreDTO() : dto));
    }

    @PostMapping("/{id}/order")
    public Result<WorkOrder> createOrder(@PathVariable Long id,
                                         @RequestBody(required = false) CreateOrderDTO dto) {
        return Result.success(alarmService.createOrder(id, dto == null ? null : dto.getOperator()));
    }
}
