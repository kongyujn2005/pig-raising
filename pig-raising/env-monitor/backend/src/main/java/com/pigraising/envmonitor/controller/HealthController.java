package com.pigraising.envmonitor.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pigraising.envmonitor.common.Result;

/**
 * 服务健康检查接口。
 *
 * <p>实际访问路径：GET /api/health（context-path=/api）。</p>
 */
@RestController
public class HealthController {

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", "env-monitor-backend");
        data.put("subsystem", "环境感知与数据采集");
        data.put("status", "UP");
        data.put("port", 8101);
        data.put("db", "env_monitor");
        data.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return Result.ok(data);
    }
}
