package com.pigraising.envmonitor.controller;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pigraising.envmonitor.common.Result;

/**
 * 环境数据采集模块接口：采集任务列表。
 */
@RestController
public class CollectController {

    private final JdbcTemplate jdbc;

    public CollectController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/collect/tasks")
    public Result<List<Map<String, Object>>> tasks() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT task_name, barn_code, params, freq_seconds, today_count, "
                + "last_collect, enabled FROM em_collect_task ORDER BY id");
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("task_name"));
            item.put("barn", row.get("barn_code"));
            item.put("params", row.get("params"));
            item.put("freq", row.get("freq_seconds") + "秒/次");
            item.put("on", ((Number) row.get("enabled")).intValue() == 1);
            Object lastObj = row.get("last_collect");
            LocalDateTime last = null;
            if (lastObj instanceof Timestamp) {
                last = ((Timestamp) lastObj).toLocalDateTime();
            } else if (lastObj instanceof LocalDateTime) {
                last = (LocalDateTime) lastObj;
            }
            item.put("last", last == null ? "-" : last.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            item.put("today", countText(((Number) row.get("today_count")).longValue()));
            data.add(item);
        }
        return Result.ok(data);
    }

    /** 采集条数格式化：超一万条显示为 x.xx万条 */
    private String countText(long count) {
        if (count >= 10000) {
            return String.format("%.2f万条", count / 10000.0);
        }
        return count + "条";
    }
}
