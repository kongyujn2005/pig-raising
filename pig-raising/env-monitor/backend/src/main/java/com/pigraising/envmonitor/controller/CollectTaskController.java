package com.pigraising.envmonitor.controller;

import com.pigraising.envmonitor.common.Result;
import com.pigraising.envmonitor.dto.StatusRequest;
import com.pigraising.envmonitor.entity.CollectTask;
import com.pigraising.envmonitor.service.CollectTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 采集任务
 */
@RestController
@RequestMapping("/collect/tasks")
@RequiredArgsConstructor
public class CollectTaskController {

    private final CollectTaskService collectTaskService;

    @GetMapping
    public Result<List<CollectTask>> list() {
        return Result.success(collectTaskService.listTasks());
    }

    /**
     * 启停采集任务：请求体 {"status":"运行中"} 或 {"status":"已暂停"}，不传 status 则在两种状态间切换
     */
    @PutMapping("/{id}/status")
    public Result<CollectTask> updateStatus(@PathVariable Long id,
                                           @RequestBody(required = false) StatusRequest request) {
        String status = request == null ? null : request.getStatus();
        boolean validStatus = !StringUtils.hasText(status)
                || CollectTaskService.STATUS_RUNNING.equals(status)
                || CollectTaskService.STATUS_PAUSED.equals(status);
        if (!validStatus) {
            return Result.error(400, "status 只能为「运行中」或「已暂停」");
        }

        CollectTask task = collectTaskService.updateStatus(id, status);
        if (task == null) {
            return Result.error(404, "采集任务不存在：" + id);
        }
        return Result.success(task);
    }
}
