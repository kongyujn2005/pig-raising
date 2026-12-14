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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pigraising.envmonitor.common.Result;

/**
 * 阈值参数配置 / 阈值模板管理模块接口。
 */
@RestController
@RequestMapping("/threshold")
public class ThresholdController {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ThresholdController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 栏舍阈值配置（barn 缺省返回全部栏舍） */
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list(@RequestParam(required = false) String barn) {
        StringBuilder sql = new StringBuilder(
                "SELECT barn_code, param_key, warn_lower, alarm_lower, "
                + "alarm_upper, warn_upper, duration_min FROM em_threshold_config ");
        List<Object> args = new ArrayList<>();
        if (barn != null && !barn.isEmpty()) {
            sql.append("WHERE barn_code = ? ");
            args.add(barn);
        }
        sql.append("ORDER BY barn_code, id");

        List<Map<String, Object>> rows = jdbc.queryForList(sql.toString(), args.toArray());
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("barn", row.get("barn_code"));
            item.put("param", row.get("param_key"));
            item.put("warnLower", row.get("warn_lower"));
            item.put("alarmLower", row.get("alarm_lower"));
            item.put("alarmUpper", row.get("alarm_upper"));
            item.put("warnUpper", row.get("warn_upper"));
            item.put("duration", row.get("duration_min"));
            data.add(item);
        }
        return Result.ok(data);
    }

    /** 阈值模板列表（rulesJson 解析为结构化对象） */
    @GetMapping("/templates")
    public Result<List<Map<String, Object>>> templates() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT template_code, template_name, description, rules_json, "
                + "applied_barns, update_time FROM em_threshold_template ORDER BY id");
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", row.get("template_code"));
            item.put("name", row.get("template_name"));
            item.put("desc", row.get("description"));
            item.put("rules", parseRules((String) row.get("rules_json")));
            String applied = (String) row.get("applied_barns");
            List<String> barns = new ArrayList<>();
            if (applied != null && !applied.isEmpty()) {
                for (String barn : applied.split(",")) {
                    barns.add(barn.trim());
                }
            }
            item.put("applied", barns);
            Object update = row.get("update_time");
            item.put("up", update == null ? "" : String.valueOf(update).substring(0, 10));
            data.add(item);
        }
        return Result.ok(data);
    }

    /** rules_json 形如 {"temp":[18,32],"hum":[55,75]}，解析失败时返回空对象 */
    private Map<String, Object> parseRules(String json) {
        Map<String, Object> rules = new LinkedHashMap<>();
        if (json == null || json.isEmpty()) {
            return rules;
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, Map.class);
            for (Map.Entry<String, Object> entry : parsed.entrySet()) {
                Object value = entry.getValue();
                if (value instanceof List && ((List<?>) value).size() == 2) {
                    List<?> pair = (List<?>) value;
                    List<Number> range = new ArrayList<>();
                    range.add(((Number) pair.get(0)).doubleValue());
                    range.add(((Number) pair.get(1)).doubleValue());
                    rules.put(entry.getKey(), range);
                }
            }
        } catch (Exception ignored) {
            // 模板规则 JSON 异常时按空规则返回，不阻断接口
        }
        return rules;
    }
}
