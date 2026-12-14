package com.teamproject.monitor.model;

import java.time.LocalDateTime;

/**
 * 规则运行时状态（自动调控页展示）。
 */
public class RuleRuntime {

    public String ruleId;
    public String ruleName;
    public String houseId;
    public String houseName;
    public String category;
    public String categoryName;
    public String species;
    public String speciesName;
    public String metric;
    public String metricName;
    public String metricUnit;
    public boolean enabled;
    public String priority;
    public String priorityName;
    public String state;
    public String stateName;
    public boolean conditionMet;
    public double currentValue;
    public double threshold;
    public int debounceProgress;
    public int pendingSeconds;
    public int cooldownRemaining;
    public LocalDateTime lastActionAt;
    public boolean active;

    public RuleRuntime() {
    }
}
