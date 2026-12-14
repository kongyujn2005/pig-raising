package com.pigraising.systembase.controller;

import com.pigraising.systembase.common.Result;
import com.pigraising.systembase.dto.PageResult;
import com.pigraising.systembase.entity.OperationLog;
import com.pigraising.systembase.service.OperationLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 操作日志审计：分页查询、详情、补录与清理
 */
@RestController
@RequestMapping("/logs")
@RequiredArgsConstructor
public class OperationLogController {

    private final OperationLogService operationLogService;

    /**
     * 日志分页：时间格式 yyyy-MM-dd HH:mm:ss
     */
    @GetMapping
    public Result<PageResult<OperationLog>> page(
            @RequestParam(required = false) String operator,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime beginTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(operationLogService.page(operator, actionType, beginTime, endTime, pageNum, pageSize));
    }

    /**
     * 日志详情
     */
    @GetMapping("/{id}")
    public Result<OperationLog> detail(@PathVariable Long id) {
        OperationLog log = operationLogService.findById(id);
        if (log == null) {
            return Result.error(404, "日志不存在：" + id);
        }
        return Result.success(log);
    }

    /**
     * 补录一条操作日志（供未接入统一拦截的子系统使用）
     */
    @PostMapping
    public Result<OperationLog> create(@RequestBody OperationLog log) {
        return Result.success(operationLogService.create(log));
    }

    /**
     * 删除日志（审计清理用，正常业务不应调用）
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!operationLogService.delete(id)) {
            return Result.error(404, "日志不存在：" + id);
        }
        return Result.success(null);
    }
}
