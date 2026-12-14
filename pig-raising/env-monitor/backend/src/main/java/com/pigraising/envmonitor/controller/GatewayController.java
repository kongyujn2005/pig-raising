package com.pigraising.envmonitor.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pigraising.envmonitor.common.Result;

/**
 * 传感器通信对接模块接口：通信网关列表。
 */
@RestController
public class GatewayController {

    private final JdbcTemplate jdbc;

    public GatewayController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/gateway/list")
    public Result<List<Map<String, Object>>> list() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT gateway_code, protocol, ip_address, device_count, latency_ms, "
                + "online_status, uptime_days FROM em_gateway ORDER BY id");
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.get("gateway_code"));
            item.put("protocol", row.get("protocol"));
            item.put("ip", row.get("ip_address"));
            item.put("on", ((Number) row.get("online_status")).intValue() == 1);
            item.put("devs", row.get("device_count"));
            item.put("lat", row.get("latency_ms"));
            item.put("up", row.get("uptime_days") + "天");
            data.add(item);
        }
        return Result.ok(data);
    }
}
