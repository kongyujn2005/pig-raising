package com.pigraising.systembase.controller;

import com.pigraising.systembase.common.Result;
import com.pigraising.systembase.dto.BackupCreateRequest;
import com.pigraising.systembase.entity.BackupRecord;
import com.pigraising.systembase.service.BackupService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 系统备份与恢复：备份台账、立即备份、恢复与删除
 */
@RestController
@RequestMapping("/backups")
@RequiredArgsConstructor
public class BackupController {

    private final BackupService backupService;

    /**
     * 备份记录列表，按创建时间倒序
     */
    @GetMapping
    public Result<List<BackupRecord>> list() {
        return Result.success(backupService.list());
    }

    /**
     * 备份记录详情
     */
    @GetMapping("/{id}")
    public Result<BackupRecord> detail(@PathVariable Long id) {
        BackupRecord record = backupService.findById(id);
        if (record == null) {
            return Result.error(404, "备份记录不存在：" + id);
        }
        return Result.success(record);
    }

    /**
     * 立即备份，请求体可省略；{"backupType":"手动","operator":"王建军"} 可覆盖默认值
     */
    @PostMapping
    public Result<BackupRecord> create(@RequestBody(required = false) BackupCreateRequest request) {
        return Result.success(backupService.create(request));
    }

    /**
     * 恢复备份：刷新最近恢复时间，真实数据回滚需运维在服务器执行
     */
    @PutMapping("/{id}/restore")
    public Result<BackupRecord> restore(@PathVariable Long id) {
        BackupRecord record = backupService.restore(id);
        if (record == null) {
            return Result.error(404, "备份记录不存在：" + id);
        }
        return Result.success(record);
    }

    /**
     * 删除备份记录
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!backupService.delete(id)) {
            return Result.error(404, "备份记录不存在：" + id);
        }
        return Result.success(null);
    }
}
