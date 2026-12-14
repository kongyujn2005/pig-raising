package com.mes.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查（无需登录）
 */
@RestController
@RequestMapping("/health")
public class HealthController {

    @Value("${mes.app.name:云铸智造执行系统}")
    private String appName;

    @Value("${mes.app.version:V1.0}")
    private String appVersion;

    @GetMapping({"", "/"})
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("app", appName);
        data.put("version", appVersion);
        data.put("time", LocalDateTime.now());
        return Result.ok(data);
    }
}
