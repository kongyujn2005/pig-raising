package com.teamproject.monitor.support;

import java.util.Map;

/**
 * 枚举值到中文名称的统一映射。
 */
public final class Labels {

    private static final Map<String, String> DEVICE_TYPE = Map.of(
            "FAN", "风机",
            "PUMP", "水泵",
            "AERATOR", "增氧机",
            "VALVE", "灌溉阀",
            "SENSOR", "传感器",
            "CAMERA", "摄像头",
            "OTHER", "其他"
    );

    private static final Map<String, String> DEVICE_STATUS = Map.of(
            "ONLINE", "在线",
            "OFFLINE", "离线",
            "FAULT", "故障"
    );

    private static final Map<String, String> PRIORITY = Map.of(
            "EMERGENCY", "紧急",
            "NORMAL", "常规"
    );

    private static final Map<String, String> METRIC = Map.ofEntries(
            Map.entry("temperature", "温度"),
            Map.entry("humidity", "湿度"),
            Map.entry("airTemp", "空气温度"),
            Map.entry("airHumidity", "空气湿度"),
            Map.entry("ammonia", "氨气"),
            Map.entry("co2", "二氧化碳"),
            Map.entry("h2s", "硫化氢"),
            Map.entry("light", "光照"),
            Map.entry("dust", "粉尘"),
            Map.entry("waterTemp", "水温"),
            Map.entry("dissolvedOxygen", "溶解氧"),
            Map.entry("ph", "pH"),
            Map.entry("ammoniaNitrogen", "氨氮"),
            Map.entry("nitrite", "亚硝酸盐"),
            Map.entry("turbidity", "浊度"),
            Map.entry("salinity", "盐度"),
            Map.entry("soilTemp", "土壤温度"),
            Map.entry("soilMoisture", "土壤水分"),
            Map.entry("soilPh", "土壤pH"),
            Map.entry("ec", "EC电导率")
    );

    private static final Map<String, String> RULE_ACTION = Map.of(
            "START_FAN", "启动风机",
            "START_AERATOR", "启动增氧机",
            "START_IRRIGATION", "开启灌溉阀"
    );

    private static final Map<String, String> LOG_ACTION = Map.of(
            "START", "自动启动",
            "STOP", "自动停止",
            "FAILOVER", "故障切换",
            "MANUAL_START", "人工启动",
            "MANUAL_STOP", "人工停止",
            "LOCK", "人工锁定",
            "UNLOCK", "解除锁定",
            "RECOVER", "故障恢复"
    );

    private static final Map<String, String> RESULT = Map.of(
            "SUCCESS", "执行成功",
            "FAILED", "执行失败",
            "RETRYING", "重试中",
            "SKIPPED", "已跳过",
            "FAILOVER", "故障切换成功"
    );

    private static final Map<String, String> SOURCE = Map.of(
            "AUTO", "自动联动",
            "MANUAL", "人工操作",
            "SYSTEM", "系统"
    );

    private static final Map<String, String> ALARM_LEVEL = Map.of(
            "CRITICAL", "严重",
            "MAJOR", "重要",
            "MINOR", "一般"
    );

    private static final Map<String, String> ALARM_TYPE = Map.of(
            "DEVICE_FAULT", "设备故障",
            "EXEC_FAIL", "执行失败",
            "OFFLINE", "设备离线",
            "RECOVER", "设备恢复"
    );

    private static final Map<String, String> ALARM_STATUS = Map.of(
            "OPEN", "待处理",
            "ACK", "已确认",
            "RESOLVED", "已恢复"
    );

    private static final Map<String, String> RULE_STATE = Map.of(
            "LISTENING", "监听中",
            "DEBOUNCING", "防抖计时",
            "COOLDOWN", "动作冷却",
            "EXECUTING", "指令执行",
            "RUNNING", "已生效",
            "PAUSED", "人工锁定暂停",
            "DISABLED", "已停用",
            "IDLE", "监听中"
    );

    private static final Map<String, String> VIDEO_EVENT = Map.of(
            "HIGH_TEMP_VENT", "高温通风联动",
            "VENT_STOP", "通风关停",
            "LOW_OXYGEN", "溶氧不足增氧",
            "IRRIGATION", "缺水灌溉联动",
            "FAULT", "设备故障",
            "MANUAL", "人工接管",
            "OVER_TEMP", "超温告警"
    );

    private Labels() {
    }

    public static String deviceType(String type) {
        return DEVICE_TYPE.getOrDefault(type, "其他");
    }

    public static String deviceStatus(String status) {
        return DEVICE_STATUS.getOrDefault(status, status);
    }

    public static String priority(String priority) {
        return PRIORITY.getOrDefault(priority, priority);
    }

    public static String metric(String metric) {
        return METRIC.getOrDefault(metric, metric);
    }

    public static String ruleAction(String action) {
        return RULE_ACTION.getOrDefault(action, action);
    }

    public static String logAction(String action) {
        return LOG_ACTION.getOrDefault(action, action);
    }

    public static String result(String result) {
        return RESULT.getOrDefault(result, result);
    }

    public static String source(String source) {
        return SOURCE.getOrDefault(source, source);
    }

    public static String alarmLevel(String level) {
        return ALARM_LEVEL.getOrDefault(level, level);
    }

    public static String alarmType(String type) {
        return ALARM_TYPE.getOrDefault(type, type);
    }

    public static String alarmStatus(String status) {
        return ALARM_STATUS.getOrDefault(status, status);
    }

    public static String ruleState(String state) {
        return RULE_STATE.getOrDefault(state, state);
    }

    public static String videoEvent(String eventType) {
        return VIDEO_EVENT.getOrDefault(eventType, eventType);
    }

    public static String fanLevel(int level) {
        return switch (level) {
            case 0 -> "停止";
            case 1 -> "一档";
            case 2 -> "二档";
            case 3 -> "三档";
            default -> level + "档";
        };
    }

    public static String operatorText(String operator) {
        if (operator == null) {
            return "";
        }
        return switch (operator) {
            case ">=" -> "≥";
            case "<=" -> "≤";
            default -> operator;
        };
    }

    public static String metricUnit(String metric) {
        if (metric == null) {
            return "";
        }
        return switch (metric) {
            case "humidity", "airHumidity", "soilMoisture" -> "%";
            case "ammonia", "co2", "h2s" -> "ppm";
            case "light" -> "lx";
            case "dust" -> "mg/m³";
            case "dissolvedOxygen", "ammoniaNitrogen", "nitrite" -> "mg/L";
            case "ph", "soilPh" -> "";
            case "turbidity" -> "NTU";
            case "salinity" -> "‰";
            case "ec" -> "mS/cm";
            default -> "℃";
        };
    }
}
