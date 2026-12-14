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
 * 数据清洗过滤模块接口：清洗规则列表。
 */
@RestController
public class CleanController {

    private final JdbcTemplate jdbc;

    public CleanController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/clean/rules")
    public Result<List<Map<String, Object>>> rules() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT rule_name, rule_type, rule_desc, hit_count, enabled "
                + "FROM em_clean_rule ORDER BY id");
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("rule_name"));
            item.put("type", row.get("rule_type"));
            item.put("desc", row.get("rule_desc"));
            item.put("hits", row.get("hit_count"));
            item.put("on", ((Number) row.get("enabled")).intValue() == 1);
            data.add(item);
        }
        return Result.ok(data);
    }
}
