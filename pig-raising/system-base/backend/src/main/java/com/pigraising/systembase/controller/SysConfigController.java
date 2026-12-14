package com.pigraising.systembase.controller;

import com.pigraising.systembase.common.Result;
import com.pigraising.systembase.dto.ConfigUpdateRequest;
import com.pigraising.systembase.entity.SysConfig;
import com.pigraising.systembase.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 系统基础配置：键值配置查询与保存
 */
@RestController
@RequestMapping("/configs")
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigService sysConfigService;

    /**
     * 配置项列表
     */
    @GetMapping
    public Result<List<SysConfig>> list() {
        return Result.success(sysConfigService.list());
    }

    /**
     * 批量保存配置，请求体 [{"id":1,"configValue":"智慧养殖环境监控与预警系统"},{"id":4,"configValue":"false"}]
     */
    @PutMapping
    public Result<Map<String, Object>> updateBatch(@RequestBody List<ConfigUpdateRequest> requests) {
        int updated = sysConfigService.updateBatch(requests);
        return Result.success(Map.of("updated", updated));
    }

    /**
     * 更新单个配置项
     */
    @PutMapping("/{id}")
    public Result<SysConfig> update(@PathVariable Long id, @RequestBody ConfigUpdateRequest request) {
        request.setId(id);
        SysConfig config = sysConfigService.update(request);
        if (config == null) {
            return Result.error(404, "配置项不存在：" + id);
        }
        return Result.success(config);
    }
}
