package com.pigraising.envmonitor.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.pigraising.envmonitor.common.Result;

/**
 * 实时数据展示 / 历史数据存储模块接口。
 *
 * <p>数据来源 em_env_data（清洗后明细），实时读数取各栏舍各参数最新一条，
 * 历史曲线按 collect_time 分组透视。</p>
 */
@RestController
@RequestMapping("/env")
public class EnvDataController {

    /** 环境参数标识 → 展示字段名 */
    private static final String[] PARAM_KEYS = {"temp", "hum", "nh3", "co2", "lux", "pm"};

    private final JdbcTemplate jdbc;

    public EnvDataController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 各栏舍实时环境读数（每栏舍每参数取最新一条清洗后数据） */
    @GetMapping("/realtime")
    public Result<List<Map<String, Object>>> realtime() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT e.barn_code, e.param_key, e.param_value, e.collect_time "
                + "FROM em_env_data e "
                + "JOIN (SELECT barn_code, param_key, MAX(collect_time) AS mt "
                + "      FROM em_env_data WHERE cleaned = 1 "
                + "      GROUP BY barn_code, param_key) m "
                + "  ON e.barn_code = m.barn_code AND e.param_key = m.param_key "
                + " AND e.collect_time = m.mt");

        Map<String, Map<String, Object>> byBarn = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String barn = String.valueOf(row.get("barn_code"));
            Map<String, Object> item = byBarn.get(barn);
            if (item == null) {
                item = new LinkedHashMap<>();
                item.put("barn", barn);
                item.put("ts", String.valueOf(row.get("collect_time")));
                byBarn.put(barn, item);
            }
            item.put(String.valueOf(row.get("param_key")), row.get("param_value"));
        }
        return Result.ok(new ArrayList<>(byBarn.values()));
    }

    /** 栏舍历史曲线（默认 A1 舍最近 24 小时，10 分钟粒度） */
    @GetMapping("/history")
    public Result<Map<String, Object>> history(
            @RequestParam(defaultValue = "A1") String barn,
            @RequestParam(defaultValue = "24") int hours) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT DATE_FORMAT(collect_time, '%H:%i') AS t, "
                + "MAX(CASE WHEN param_key = 'temp' THEN param_value END) AS temp, "
                + "MAX(CASE WHEN param_key = 'hum' THEN param_value END) AS hum, "
                + "MAX(CASE WHEN param_key = 'nh3' THEN param_value END) AS nh3, "
                + "MAX(CASE WHEN param_key = 'co2' THEN param_value END) AS co2 "
                + "FROM em_env_data "
                + "WHERE barn_code = ? AND cleaned = 1 "
                + "  AND collect_time >= DATE_SUB(NOW(), INTERVAL ? HOUR) "
                + "GROUP BY collect_time ORDER BY collect_time",
                barn, hours);

        List<Map<String, Object>> points = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("t", row.get("t"));
            for (String key : new String[]{"temp", "hum", "nh3", "co2"}) {
                Object value = row.get(key);
                point.put(key, value == null ? null : ((Number) value).doubleValue());
            }
            points.add(point);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("barn", barn);
        data.put("hours", hours);
        data.put("points", points);
        return Result.ok(data);
    }

    /** 供告警子系统等调用的参数键清单（预留联调） */
    @GetMapping("/params")
    public Result<List<String>> params() {
        List<String> keys = new ArrayList<>();
        for (String key : PARAM_KEYS) {
            keys.add(key);
        }
        return Result.ok(keys);
    }
}
