package com.pigraising.envmonitor.controller;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pigraising.envmonitor.common.Result;

/**
 * 传感器通信对接模块接口：传感器通信状态列表。
 */
@RestController
public class SensorController {

    private final JdbcTemplate jdbc;

    public SensorController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/sensor/list")
    public Result<List<Map<String, Object>>> list() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT sensor_code, barn_code, sensor_type, protocol, gateway_code, "
                + "signal_level, last_heartbeat, latency_ms, online_status FROM em_sensor ORDER BY id");
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.get("sensor_code"));
            item.put("barn", row.get("barn_code"));
            item.put("type", row.get("sensor_type"));
            item.put("proto", row.get("protocol"));
            item.put("gw", row.get("gateway_code"));
            item.put("sig", row.get("signal_level"));
            item.put("hb", relative(row.get("last_heartbeat")));
            item.put("lat", row.get("latency_ms"));
            int status = ((Number) row.get("online_status")).intValue();
            item.put("st", status == 1 ? "on" : status == 0 ? "off" : "warn");
            data.add(item);
        }
        return Result.ok(data);
    }

    /** 把最后心跳时间转成「x秒前 / x分钟前 / x小时前」
     *  兼容 Connector/J 8.x 的两种映射：DATETIME 可能返回 LocalDateTime 或 Timestamp */
    private String relative(Object time) {
        LocalDateTime dateTime = toDateTime(time);
        if (dateTime == null) {
            return "无心跳";
        }
        long seconds = Duration.between(dateTime, LocalDateTime.now()).getSeconds();
        if (seconds < 0) {
            seconds = 0;
        }
        if (seconds < 60) {
            return seconds + "秒前";
        }
        if (seconds < 3600) {
            return seconds / 60 + "分钟前";
        }
        if (seconds < 86400) {
            return seconds / 3600 + "小时前";
        }
        return seconds / 86400 + "天前";
    }

    private LocalDateTime toDateTime(Object value) {
        if (value instanceof Timestamp) {
            return ((Timestamp) value).toLocalDateTime();
        }
        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }
        return null;
    }
}
