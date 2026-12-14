package com.teamproject.monitor.model;

import java.time.LocalDateTime;

/**
 * 自动调控规则。
 */
public class Rule {

    public String id;
    public String name;
    public String houseId;
    public String houseName;
    public String category;
    public String categoryName;
    public String species;
    public String speciesName;
    public Boolean enabled;
    public String priority;
    public String priorityName;
    public String metric;
    public String metricName;
    public String operator;
    public double threshold;
    public int debounceSeconds;
    public int minIntervalSeconds;
    public String effectiveStart;
    public String effectiveEnd;
    public String action;
    public String actionName;
    public int fanLevel;
    public int fanCount;
    public boolean startPump;
    public double stopThreshold;
    public int version;
    public int hitCount;
    public LocalDateTime lastHitAt;
    public LocalDateTime updatedAt;

    public Rule() {
    }

    public Rule(String id, String name, String houseId) {
        this.id = id;
        this.name = name;
        this.houseId = houseId;
    }
}
