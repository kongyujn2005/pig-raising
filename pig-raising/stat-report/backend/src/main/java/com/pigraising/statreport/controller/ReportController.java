package com.pigraising.statreport.controller;

import com.pigraising.statreport.common.Result;
import com.pigraising.statreport.dto.ReportCreateRequest;
import com.pigraising.statreport.entity.ReportTask;
import com.pigraising.statreport.service.ReportTaskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 统计分析报表接口（对应「统计分析报表」模块）。
 *
 * 前端调用地址：http://localhost:8105/api/report/tasks
 */
@RestController
@RequestMapping("/report")
public class ReportController {

    private final ReportTaskService reportTaskService;

    public ReportController(ReportTaskService reportTaskService) {
        this.reportTaskService = reportTaskService;
    }

    /** 报表中心列表 */
    @GetMapping("/tasks")
    public Result<List<ReportTask>> tasks(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(reportTaskService.list(limit));
    }

    /** 任务详情（前端轮询生成进度） */
    @GetMapping("/tasks/{id}")
    public Result<ReportTask> task(@PathVariable Long id) {
        ReportTask task = reportTaskService.getById(id);
        if (task == null) {
            return Result.fail(404, "报表任务不存在：" + id);
        }
        return Result.ok(task);
    }

    /** 提交报表生成请求 */
    @PostMapping("/tasks")
    public Result<ReportTask> create(@Valid @RequestBody ReportCreateRequest request) {
        return Result.ok(reportTaskService.create(request));
    }
}
