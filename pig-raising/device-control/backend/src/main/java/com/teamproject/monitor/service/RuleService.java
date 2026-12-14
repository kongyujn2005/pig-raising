package com.teamproject.monitor.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.teamproject.monitor.model.HouseEnv;
import com.teamproject.monitor.model.Rule;
import com.teamproject.monitor.store.DataStore;
import com.teamproject.monitor.support.ApiException;
import com.teamproject.monitor.support.Labels;

/**
 * 联动策略配置服务。
 */
@Service
public class RuleService {

    private static final Set<String> METRICS = Set.of(
            "temperature", "humidity", "airTemp", "airHumidity", "ammonia", "co2", "h2s",
            "light", "dust", "waterTemp", "dissolvedOxygen", "ph", "ammoniaNitrogen", "nitrite",
            "turbidity", "salinity", "soilTemp", "soilMoisture", "soilPh", "ec");

    private static final Set<String> ACTIONS = Set.of(
            "START_FAN", "START_AERATOR", "START_IRRIGATION");

    private final DataStore store;

    public RuleService(DataStore store) {
        this.store = store;
    }

    public List<Rule> list() {
        List<Rule> result = new ArrayList<>(store.rules.values());
        result.sort(Comparator
                .comparing((Rule rule) -> "EMERGENCY".equals(rule.priority) ? 0 : 1)
                .thenComparing(rule -> rule.id == null ? "" : rule.id));
        return result;
    }

    public Rule create(Rule input) {
        synchronized (store.lock) {
            if (input == null || input.name == null || input.name.isBlank()) {
                throw ApiException.badRequest("规则名称不能为空");
            }
            String houseId = input.houseId;
            String houseName = houseId == null ? null : store.houses.get(houseId);
            if (houseName == null) {
                throw ApiException.badRequest("猪舍不存在：" + houseId);
            }

            Rule rule = new Rule(nextRuleId(), input.name, houseId);
            rule.houseName = houseName;
            rule.enabled = input.enabled == null || input.enabled;
            rule.priority = normalizePriority(input.priority);
            rule.metric = normalizeMetric(input.metric);
            rule.operator = normalizeOperator(input.operator);
            rule.threshold = input.threshold == 0 ? 28.0 : input.threshold;
            rule.debounceSeconds = input.debounceSeconds > 0 ? input.debounceSeconds : 30;
            rule.minIntervalSeconds = input.minIntervalSeconds > 0 ? input.minIntervalSeconds : 180;
            rule.effectiveStart = normalizeTime(input.effectiveStart, "00:00");
            rule.effectiveEnd = normalizeTime(input.effectiveEnd, "23:59");
            rule.action = normalizeAction(input.action);
            rule.fanLevel = input.fanLevel <= 0 ? 1 : Math.min(2, input.fanLevel);
            rule.fanCount = input.fanCount <= 0 ? 2 : input.fanCount;
            rule.startPump = input.startPump;
            rule.stopThreshold = input.stopThreshold > 0 ? input.stopThreshold : rule.threshold - 2;
            rule.version = 1;
            rule.hitCount = 0;
            rule.updatedAt = LocalDateTime.now();
            fillNames(rule);
            store.rules.put(rule.id, rule);
            return rule;
        }
    }

    public Rule update(String id, Rule input) {
        synchronized (store.lock) {
            Rule rule = get(id);
            if (input.name != null && !input.name.isBlank()) {
                rule.name = input.name;
            }
            if (input.houseId != null && !input.houseId.isBlank()) {
                String houseName = store.houses.get(input.houseId);
                if (houseName == null) {
                    throw ApiException.badRequest("猪舍不存在：" + input.houseId);
                }
                rule.houseId = input.houseId;
                rule.houseName = houseName;
            }
            if (input.enabled != null) {
                rule.enabled = input.enabled;
            }
            if (input.priority != null && !input.priority.isBlank()) {
                rule.priority = normalizePriority(input.priority);
            }
            if (input.metric != null && !input.metric.isBlank()) {
                rule.metric = normalizeMetric(input.metric);
            }
            if (input.operator != null && !input.operator.isBlank()) {
                rule.operator = normalizeOperator(input.operator);
            }
            if (input.threshold > 0) {
                rule.threshold = input.threshold;
            }
            if (input.debounceSeconds > 0) {
                rule.debounceSeconds = input.debounceSeconds;
            }
            if (input.minIntervalSeconds > 0) {
                rule.minIntervalSeconds = input.minIntervalSeconds;
            }
            if (input.effectiveStart != null && !input.effectiveStart.isBlank()) {
                rule.effectiveStart = normalizeTime(input.effectiveStart, "00:00");
            }
            if (input.effectiveEnd != null && !input.effectiveEnd.isBlank()) {
                rule.effectiveEnd = normalizeTime(input.effectiveEnd, "23:59");
            }
            if (input.action != null && !input.action.isBlank()) {
                rule.action = normalizeAction(input.action);
            }
            if (input.fanLevel > 0) {
                rule.fanLevel = Math.min(2, input.fanLevel);
            }
            if (input.fanCount > 0) {
                rule.fanCount = input.fanCount;
            }
            rule.startPump = input.startPump;
            if (input.stopThreshold > 0) {
                rule.stopThreshold = input.stopThreshold;
            }
            rule.version++;
            rule.updatedAt = LocalDateTime.now();
            fillNames(rule);
            return rule;
        }
    }

    public void delete(String id) {
        synchronized (store.lock) {
            if (store.rules.remove(id) == null) {
                throw ApiException.notFound("规则不存在：" + id);
            }
        }
    }

    public Rule toggle(String id, Boolean enabled) {
        synchronized (store.lock) {
            Rule rule = get(id);
            rule.enabled = enabled != null ? enabled : !Boolean.TRUE.equals(rule.enabled);
            rule.updatedAt = LocalDateTime.now();
            return rule;
        }
    }

    private Rule get(String id) {
        Rule rule = store.rules.get(id);
        if (rule == null) {
            throw ApiException.notFound("规则不存在：" + id);
        }
        return rule;
    }

    private String nextRuleId() {
        int max = 0;
        for (String id : store.rules.keySet()) {
            if (id.startsWith("RULE-")) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(5)));
                } catch (NumberFormatException ignored) {
                    // 忽略非标准编号
                }
            }
        }
        return "RULE-" + String.format("%03d", max + 1);
    }

    private void fillNames(Rule rule) {
        rule.houseName = store.houses.getOrDefault(rule.houseId, rule.houseName);
        HouseEnv env = store.env.get(rule.houseId);
        if (env != null) {
            rule.category = env.category;
            rule.categoryName = env.categoryName;
            rule.species = env.species;
            rule.speciesName = env.speciesName;
        }
        rule.priorityName = Labels.priority(rule.priority);
        rule.metricName = Labels.metric(rule.metric);
        rule.actionName = Labels.ruleAction(rule.action);
    }

    private String normalizePriority(String priority) {
        return "EMERGENCY".equalsIgnoreCase(priority) ? "EMERGENCY" : "NORMAL";
    }

    private String normalizeMetric(String metric) {
        if (metric == null) {
            return "temperature";
        }
        String value = metric.trim();
        return METRICS.contains(value) ? value : "temperature";
    }

    private String normalizeAction(String action) {
        if (action == null) {
            return "START_FAN";
        }
        String value = action.trim();
        return ACTIONS.contains(value) ? value : "START_FAN";
    }

    private String normalizeOperator(String operator) {
        if (operator == null) {
            return ">=";
        }
        return switch (operator) {
            case ">=", "<=", ">", "<" -> operator;
            default -> ">=";
        };
    }

    private String normalizeTime(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return LocalTime.parse(value).toString();
        } catch (DateTimeParseException ex) {
            return fallback;
        }
    }
}
