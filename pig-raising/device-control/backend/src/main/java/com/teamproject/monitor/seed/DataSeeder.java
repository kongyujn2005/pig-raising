package com.teamproject.monitor.seed;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.teamproject.monitor.model.Alarm;
import com.teamproject.monitor.model.Device;
import com.teamproject.monitor.model.ExecutionLog;
import com.teamproject.monitor.model.HouseEnv;
import com.teamproject.monitor.model.Rule;
import com.teamproject.monitor.model.VideoEvent;
import com.teamproject.monitor.service.VideoService;
import com.teamproject.monitor.store.DataStore;
import com.teamproject.monitor.support.FarmCatalog;
import com.teamproject.monitor.support.Labels;

/**
 * 演示种子数据：3 大类 18 个种养品种、20 个监控单元、配套传感器、执行设备与联动规则。
 * 其中 HOUSE-1 / HOUSE-2 保留原有精细化历史日志与告警，其余单元按大类模板自动生成。
 */
@Component
@Order(1)
public class DataSeeder implements CommandLineRunner {

    private final DataStore store;
    private final VideoService videoService;

    public DataSeeder(DataStore store, VideoService videoService) {
        this.store = store;
        this.videoService = videoService;
    }

    @Override
    public void run(String... args) {
        synchronized (store.lock) {
            if (store.isSeedDone()) {
                return;
            }
            LocalDateTime now = LocalDateTime.now();

            seedUnits();
            seedDevices();
            seedRules(now);
            seedHistoryLogs(now);
            seedAlarms(now);
            seedTelemetry(now);

            store.markSeedDone();
        }
    }

    // ------------------------------------------------------------------ 监控单元

    private void seedUnits() {
        // 生猪 3 个猪舍，沿用原演示数据
        addUnit("HOUSE-1", "1号猪舍", "PIG", 28.9, 66.0);
        addUnit("HOUSE-2", "2号猪舍", "PIG", 27.2, 72.0);
        addUnit("HOUSE-3", "3号猪舍", "PIG", 25.6, 63.0);

        // 畜禽养殖（其余 5 个品种）
        addUnit("HOUSE-4", "肉鸡舍", "BROILER", 26.0, 62.0);
        addUnit("HOUSE-5", "蛋鸡舍", "LAYER", 24.0, 60.0);
        addUnit("HOUSE-6", "肉牛舍", "BEEF_CATTLE", 22.0, 65.0);
        addUnit("HOUSE-7", "肉羊舍", "SHEEP", 21.0, 60.0);
        addUnit("HOUSE-8", "肉兔舍", "RABBIT", 20.0, 62.0);

        // 水产养殖（6 个品种）
        addUnit("HOUSE-9", "草鱼塘", "GRASS_CARP", 24.0, 5.2);
        addUnit("HOUSE-10", "鲈鱼塘", "SEA_BASS", 23.0, 5.5);
        addUnit("HOUSE-11", "对虾塘", "WHITE_SHRIMP", 26.0, 5.0);
        addUnit("HOUSE-12", "鲫鱼塘", "CRUCIAN", 23.0, 5.3);
        addUnit("HOUSE-13", "黄颡鱼塘", "YELLOW_CATFISH", 24.0, 5.1);
        addUnit("HOUSE-14", "蟹塘", "CRAB", 23.0, 5.4);

        // 设施种植（6 个品种）
        addUnit("HOUSE-15", "番茄棚", "TOMATO", 22.0, 68.0);
        addUnit("HOUSE-16", "黄瓜棚", "CUCUMBER", 21.0, 72.0);
        addUnit("HOUSE-17", "生菜棚", "LETTUCE", 18.0, 70.0);
        addUnit("HOUSE-18", "平菇棚", "OYSTER_MUSHROOM", 20.0, 65.0);
        addUnit("HOUSE-19", "草莓棚", "STRAWBERRY", 19.0, 66.0);
        addUnit("HOUSE-20", "辣椒棚", "PEPPER", 23.0, 64.0);
    }

    private void addUnit(String houseId, String houseName, String speciesCode,
                         double primaryValue, double secondaryValue) {
        FarmCatalog.Species species = FarmCatalog.species(speciesCode);
        store.houses.put(houseId, houseName);
        store.env.put(houseId, new HouseEnv(houseId, houseName, species, primaryValue, secondaryValue));
    }

    // ------------------------------------------------------------------ 设备

    private void seedDevices() {
        // 原 3 个猪舍设备保持不变
        addDevice("DEV-SEN-001", "温度传感器", "SENSOR", "HOUSE-1", "东侧墙 1.8m",
                "Modbus RTU", "5W", 97, null, false, "采集舍内温湿度");
        addDevice("DEV-FAN-001", "1#风机", "FAN", "HOUSE-1", "东侧墙 1.2m",
                "Modbus TCP", "1.1kW", 95, "DEV-FAN-003", false, "主用通风机组");
        addDevice("DEV-FAN-002", "2#风机", "FAN", "HOUSE-1", "东侧墙 4.6m",
                "Modbus TCP", "1.1kW", 94, "DEV-FAN-003", false, "主用通风机组");
        addDevice("DEV-FAN-003", "3#风机", "FAN", "HOUSE-1", "西侧墙 2.0m",
                "Modbus TCP", "1.1kW", 96, null, true, "备用通风机组");
        addDevice("DEV-PUMP-001", "水帘泵", "PUMP", "HOUSE-1", "北侧水帘间",
                "Modbus TCP", "0.75kW", 93, null, false, "降温水帘循环泵");
        addDevice("DEV-CAM-001", "1号猪舍摄像头", "CAMERA", "HOUSE-1", "东侧墙 3.5m",
                "ONVIF", "12W", 98, null, false, "覆盖风机区");

        addDevice("DEV-SEN-002", "温度传感器", "SENSOR", "HOUSE-2", "东侧墙 1.8m",
                "Modbus RTU", "5W", 96, null, false, "采集舍内温湿度");
        addDevice("DEV-FAN-004", "1#风机", "FAN", "HOUSE-2", "东侧墙 1.2m",
                "Modbus TCP", "1.1kW", 92, null, false, "主用通风机组");
        addDevice("DEV-FAN-005", "2#风机", "FAN", "HOUSE-2", "东侧墙 4.6m",
                "Modbus TCP", "1.1kW", 91, null, false, "主用通风机组");
        addDevice("DEV-PUMP-002", "水帘泵", "PUMP", "HOUSE-2", "北侧水帘间",
                "MQTT", "0.75kW", 94, null, false, "降温水帘循环泵");
        addDevice("DEV-CAM-002", "2号猪舍摄像头", "CAMERA", "HOUSE-2", "西侧墙 3.2m",
                "ONVIF", "12W", 97, null, false, "覆盖风机区");

        addDevice("DEV-SEN-003", "温度传感器", "SENSOR", "HOUSE-3", "南侧墙 1.8m",
                "Modbus RTU", "5W", 95, null, false, "采集舍内温湿度");
        addDevice("DEV-FAN-006", "1#风机", "FAN", "HOUSE-3", "东侧墙 1.2m",
                "Modbus TCP", "1.1kW", 93, null, false, "主用通风机组");
        addDevice("DEV-FAN-007", "2#风机", "FAN", "HOUSE-3", "东侧墙 4.6m",
                "Modbus TCP", "1.1kW", 90, null, false, "主用通风机组");
        addDevice("DEV-CAM-003", "3号猪舍摄像头", "CAMERA", "HOUSE-3", "南侧墙 3.0m",
                "ONVIF", "12W", 98, null, false, "覆盖风机区");

        // 其余 17 个监控单元：按大类生成执行机构、多参数传感器与摄像头
        for (HouseEnv env : store.env.values()) {
            if (List.of("HOUSE-1", "HOUSE-2", "HOUSE-3").contains(env.houseId)) {
                continue;
            }
            seedUnitDevices(env);
        }

        for (Device device : store.devices.values()) {
            if (device.backupId != null) {
                Device backup = store.devices.get(device.backupId);
                device.backupName = backup == null ? null : backup.name;
            }
        }
    }

    private void seedUnitDevices(HouseEnv env) {
        switch (env.category) {
            case FarmCatalog.AQUACULTURE -> {
                String base1 = addAutoDevice(env, "AERATOR", "1#增氧机", "塘口中央", "Modbus TCP", "1.5kW");
                String base2 = addAutoDevice(env, "AERATOR", "2#增氧机", "塘口东侧", "Modbus TCP", "1.5kW");
                String backup = addAutoDevice(env, "AERATOR", "3#备用增氧机", "塘口西侧", "Modbus TCP", "1.5kW");
                markBackup(base1, backup);
                markBackup(base2, backup);
                addAutoDevice(env, "PUMP", "换水泵", "进排水口", "Modbus TCP", "2.2kW");
            }
            case FarmCatalog.PLANTING -> {
                addAutoDevice(env, "FAN", "1#环流风机", "棚顶东侧", "Modbus TCP", "0.75kW");
                addAutoDevice(env, "FAN", "2#环流风机", "棚顶西侧", "Modbus TCP", "0.75kW");
                addAutoDevice(env, "VALVE", "1#灌溉阀", "种植区北侧", "MQTT", "0.2kW");
                addAutoDevice(env, "VALVE", "2#灌溉阀", "种植区南侧", "MQTT", "0.2kW");
            }
            default -> {
                String base1 = addAutoDevice(env, "FAN", "1#风机", "东侧墙 1.2m", "Modbus TCP", "1.1kW");
                String base2 = addAutoDevice(env, "FAN", "2#风机", "东侧墙 4.6m", "Modbus TCP", "1.1kW");
                String backup = addAutoDevice(env, "FAN", "3#备用风机", "西侧墙 2.0m", "Modbus TCP", "1.1kW");
                markBackup(base1, backup);
                markBackup(base2, backup);
                addAutoDevice(env, "PUMP", "水帘泵", "北侧水帘间", "Modbus TCP", "0.75kW");
            }
        }
        addUnitSensor(env);
        addUnitCamera(env);
    }

    private String addAutoDevice(HouseEnv env, String type, String name, String location,
                                 String protocol, String ratedPower) {
        String id = nextId("DEV-" + idPrefix(type) + "-");
        Device device = new Device(id, name, type, env.houseId);
        device.typeName = Labels.deviceType(type);
        device.houseName = env.houseName;
        device.category = env.category;
        device.categoryName = env.categoryName;
        device.species = env.species;
        device.speciesName = env.speciesName;
        device.location = location;
        device.protocol = protocol;
        device.ratedPower = ratedPower;
        device.status = "ONLINE";
        device.statusName = Labels.deviceStatus("ONLINE");
        device.running = false;
        device.level = 0;
        device.current = 0;
        device.health = 93 + (int) (Math.abs(id.hashCode()) % 6);
        device.remark = env.speciesName + " " + Labels.deviceType(type);
        store.devices.put(id, device);
        return id;
    }

    private void markBackup(String deviceId, String backupId) {
        Device device = store.devices.get(deviceId);
        Device backup = store.devices.get(backupId);
        if (device == null || backup == null) {
            return;
        }
        device.backupId = backupId;
        device.backupName = backup.name;
        backup.isBackup = true;
        backup.remark = "备用 " + Labels.deviceType(backup.type) + "，主用故障时自动切换";
    }

    private void addUnitSensor(HouseEnv env) {
        String id = nextId("DEV-SEN-");
        Device device = new Device(id, env.speciesName + "多参数传感器", "SENSOR", env.houseId);
        device.typeName = Labels.deviceType("SENSOR");
        device.houseName = env.houseName;
        device.category = env.category;
        device.categoryName = env.categoryName;
        device.species = env.species;
        device.speciesName = env.speciesName;
        device.sensorCode = "MULTI";
        device.sensorName = String.join("、", env.sensors.stream().map(s -> s.name).toList());
        device.sensorUnit = "多参数";
        device.location = "单元中央 1.8m";
        device.protocol = "Modbus RTU";
        device.ratedPower = "5W";
        device.status = "ONLINE";
        device.statusName = Labels.deviceStatus("ONLINE");
        device.running = false;
        device.level = 0;
        device.current = 0;
        device.health = 96;
        device.remark = "采集 " + env.sensors.size() + " 项环境参数";
        store.devices.put(id, device);
    }

    private void addUnitCamera(HouseEnv env) {
        String id = nextId("DEV-CAM-");
        Device device = new Device(id, env.houseName + "摄像头", "CAMERA", env.houseId);
        device.typeName = Labels.deviceType("CAMERA");
        device.houseName = env.houseName;
        device.category = env.category;
        device.categoryName = env.categoryName;
        device.species = env.species;
        device.speciesName = env.speciesName;
        device.location = "单元顶部 3.2m";
        device.protocol = "ONVIF";
        device.ratedPower = "12W";
        device.status = "ONLINE";
        device.statusName = Labels.deviceStatus("ONLINE");
        device.running = false;
        device.level = 0;
        device.current = 0;
        device.health = 97;
        device.remark = "覆盖调控执行区";
        store.devices.put(id, device);
    }

    private String nextId(String prefix) {
        int max = 0;
        for (String id : store.devices.keySet()) {
            if (id.startsWith(prefix)) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                    // 忽略非标准编号
                }
            }
        }
        return prefix + String.format("%03d", max + 1);
    }

    private String idPrefix(String type) {
        return switch (type) {
            case "AERATOR" -> "AER";
            case "VALVE" -> "VLV";
            default -> type;
        };
    }

    private void addDevice(String id, String name, String type, String houseId, String location,
                           String protocol, String ratedPower, int health, String backupId,
                           boolean isBackup, String remark) {
        HouseEnv env = store.env.get(houseId);
        Device device = new Device(id, name, type, houseId);
        device.typeName = Labels.deviceType(type);
        device.houseName = store.houses.get(houseId);
        if (env != null) {
            device.category = env.category;
            device.categoryName = env.categoryName;
            device.species = env.species;
            device.speciesName = env.speciesName;
        }
        device.location = location;
        device.protocol = protocol;
        device.ratedPower = ratedPower;
        device.status = "ONLINE";
        device.statusName = Labels.deviceStatus("ONLINE");
        device.running = false;
        device.level = 0;
        device.current = 0;
        device.health = health;
        device.backupId = backupId;
        device.isBackup = isBackup;
        device.remark = remark;
        device.backupName = backupId == null ? null
                : store.devices.containsKey(backupId) ? store.devices.get(backupId).name : null;
        store.devices.put(id, device);
    }

    // ------------------------------------------------------------------ 规则

    private void seedRules(LocalDateTime now) {
        Rule rule1 = new Rule("RULE-001", "夏季猪舍通风降温", "HOUSE-1");
        rule1.houseName = "1号猪舍";
        fillRuleScope(rule1);
        rule1.enabled = true;
        rule1.priority = "NORMAL";
        rule1.priorityName = Labels.priority("NORMAL");
        rule1.metric = "temperature";
        rule1.metricName = Labels.metric("temperature");
        rule1.operator = ">=";
        rule1.threshold = 28.0;
        rule1.debounceSeconds = 60;
        rule1.minIntervalSeconds = 180;
        rule1.effectiveStart = "00:00";
        rule1.effectiveEnd = "23:59";
        rule1.action = "START_FAN";
        rule1.actionName = Labels.ruleAction("START_FAN");
        rule1.fanLevel = 1;
        rule1.fanCount = 2;
        rule1.startPump = false;
        rule1.stopThreshold = 26.0;
        rule1.version = 3;
        rule1.hitCount = 12;
        rule1.lastHitAt = now.minusMinutes(15);
        rule1.updatedAt = now.minusDays(2);

        Rule rule2 = new Rule("RULE-002", "高温应急强排", "HOUSE-1");
        rule2.houseName = "1号猪舍";
        fillRuleScope(rule2);
        rule2.enabled = true;
        rule2.priority = "EMERGENCY";
        rule2.priorityName = Labels.priority("EMERGENCY");
        rule2.metric = "temperature";
        rule2.metricName = Labels.metric("temperature");
        rule2.operator = ">=";
        rule2.threshold = 31.0;
        rule2.debounceSeconds = 10;
        rule2.minIntervalSeconds = 120;
        rule2.effectiveStart = "00:00";
        rule2.effectiveEnd = "23:59";
        rule2.action = "START_FAN";
        rule2.actionName = Labels.ruleAction("START_FAN");
        rule2.fanLevel = 2;
        rule2.fanCount = 3;
        rule2.startPump = true;
        rule2.stopThreshold = 26.5;
        rule2.version = 1;
        rule2.hitCount = 0;
        rule2.updatedAt = now.minusDays(1);

        Rule rule3 = new Rule("RULE-003", "2号猪舍常规通风", "HOUSE-2");
        rule3.houseName = "2号猪舍";
        fillRuleScope(rule3);
        rule3.enabled = true;
        rule3.priority = "NORMAL";
        rule3.priorityName = Labels.priority("NORMAL");
        rule3.metric = "temperature";
        rule3.metricName = Labels.metric("temperature");
        rule3.operator = ">=";
        rule3.threshold = 27.5;
        rule3.debounceSeconds = 30;
        rule3.minIntervalSeconds = 180;
        rule3.effectiveStart = "00:00";
        rule3.effectiveEnd = "23:59";
        rule3.action = "START_FAN";
        rule3.actionName = Labels.ruleAction("START_FAN");
        rule3.fanLevel = 1;
        rule3.fanCount = 2;
        rule3.startPump = false;
        rule3.stopThreshold = 26.0;
        rule3.version = 2;
        rule3.hitCount = 6;
        rule3.lastHitAt = now.minusMinutes(70);
        rule3.updatedAt = now.minusDays(3);

        store.rules.put(rule1.id, rule1);
        store.rules.put(rule2.id, rule2);
        store.rules.put(rule3.id, rule3);

        for (HouseEnv env : store.env.values()) {
            if ("HOUSE-1".equals(env.houseId) || "HOUSE-2".equals(env.houseId)) {
                continue;
            }
            seedTemplateRules(env, now);
        }
    }

    private void fillRuleScope(Rule rule) {
        HouseEnv env = store.env.get(rule.houseId);
        if (env == null) {
            return;
        }
        rule.category = env.category;
        rule.categoryName = env.categoryName;
        rule.species = env.species;
        rule.speciesName = env.speciesName;
    }

    private void seedTemplateRules(HouseEnv env, LocalDateTime now) {
        switch (env.category) {
            case FarmCatalog.AQUACULTURE -> {
                Rule oxygen = baseRule(env.speciesName + "溶氧不足增氧", env, now, "NORMAL");
                oxygen.metric = "dissolvedOxygen";
                oxygen.operator = "<=";
                oxygen.threshold = 4.0;
                oxygen.stopThreshold = 5.5;
                oxygen.action = "START_AERATOR";
                oxygen.fanLevel = 1;
                oxygen.fanCount = 2;
                oxygen.startPump = false;
                oxygen.debounceSeconds = 30;
                oxygen.minIntervalSeconds = 120;
                fillRuleNames(oxygen);
                store.rules.put(oxygen.id, oxygen);

                Rule ph = baseRule(env.speciesName + "pH异常应急", env, now, "EMERGENCY");
                ph.metric = "ph";
                ph.operator = "<=";
                ph.threshold = 6.5;
                ph.stopThreshold = 7.2;
                ph.action = "START_AERATOR";
                ph.fanLevel = 2;
                ph.fanCount = 3;
                ph.startPump = true;
                ph.debounceSeconds = 10;
                ph.minIntervalSeconds = 120;
                fillRuleNames(ph);
                store.rules.put(ph.id, ph);
            }
            case FarmCatalog.PLANTING -> {
                Rule moisture = baseRule(env.speciesName + "缺水灌溉", env, now, "NORMAL");
                moisture.metric = "soilMoisture";
                moisture.operator = "<=";
                moisture.threshold = 60.0;
                moisture.stopThreshold = 72.0;
                moisture.action = "START_IRRIGATION";
                moisture.fanLevel = 1;
                moisture.fanCount = 2;
                moisture.startPump = false;
                moisture.debounceSeconds = 30;
                moisture.minIntervalSeconds = 120;
                fillRuleNames(moisture);
                store.rules.put(moisture.id, moisture);

                Rule heat = baseRule(env.speciesName + "高温应急通风", env, now, "EMERGENCY");
                heat.metric = "airTemp";
                heat.operator = ">=";
                heat.threshold = 30.0;
                heat.stopThreshold = 26.0;
                heat.action = "START_FAN";
                heat.fanLevel = 2;
                heat.fanCount = 2;
                heat.startPump = false;
                heat.debounceSeconds = 10;
                heat.minIntervalSeconds = 120;
                fillRuleNames(heat);
                store.rules.put(heat.id, heat);
            }
            default -> {
                Rule vent = baseRule(env.speciesName + "常规通风", env, now, "NORMAL");
                vent.metric = "temperature";
                vent.operator = ">=";
                vent.threshold = round1(env.temperature + 1.0);
                vent.stopThreshold = round1(env.temperature - 1.0);
                vent.action = "START_FAN";
                vent.fanLevel = 1;
                vent.fanCount = 2;
                vent.startPump = false;
                vent.debounceSeconds = 30;
                vent.minIntervalSeconds = 120;
                fillRuleNames(vent);
                store.rules.put(vent.id, vent);

                Rule ammonia = baseRule(env.speciesName + "氨气超标应急", env, now, "EMERGENCY");
                ammonia.metric = "ammonia";
                ammonia.operator = ">=";
                ammonia.threshold = 25.0;
                ammonia.stopThreshold = 12.0;
                ammonia.action = "START_FAN";
                ammonia.fanLevel = 2;
                ammonia.fanCount = 3;
                ammonia.startPump = true;
                ammonia.debounceSeconds = 10;
                ammonia.minIntervalSeconds = 120;
                fillRuleNames(ammonia);
                store.rules.put(ammonia.id, ammonia);
            }
        }
    }

    private Rule baseRule(String name, HouseEnv env, LocalDateTime now, String priority) {
        Rule rule = new Rule(nextRuleId(), name, env.houseId);
        rule.houseName = env.houseName;
        fillRuleScope(rule);
        rule.enabled = true;
        rule.priority = priority;
        rule.priorityName = Labels.priority(priority);
        rule.effectiveStart = "00:00";
        rule.effectiveEnd = "23:59";
        rule.version = 1;
        rule.hitCount = 0;
        rule.updatedAt = now;
        return rule;
    }

    private void fillRuleNames(Rule rule) {
        rule.metricName = Labels.metric(rule.metric);
        rule.actionName = Labels.ruleAction(rule.action);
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

    private static double round1(double value) {
        return Math.round(value * 10d) / 10d;
    }

    // ------------------------------------------------------------------ 历史日志

    private void seedHistoryLogs(LocalDateTime now) {
        Device fan1 = store.devices.get("DEV-FAN-001");
        Device fan2 = store.devices.get("DEV-FAN-002");
        Device pump1 = store.devices.get("DEV-PUMP-001");
        Device fan4 = store.devices.get("DEV-FAN-004");
        Device fan5 = store.devices.get("DEV-FAN-005");

        ExecutionLog log70 = historyLog(now.minusMinutes(70), "HOUSE-2", "RULE-003", "START",
                List.of(fan4, fan5),
                "温度 27.8℃ ≥ 阈值 27.5℃ 持续 30s",
                "启动 1#风机、2#风机（一档）",
                "回采电流 1.16A / 1.09A，运行状态正常", 1730);
        store.appendLog(log70);

        ExecutionLog log45 = historyLog(now.minusMinutes(45), "HOUSE-1", "RULE-001", "STOP",
                List.of(fan1, fan2, pump1),
                "温度 25.8℃ ≤ 停止阈值 26.0℃",
                "关停全部风机与水帘",
                "设备已全部停机，电流归零", 960);
        VideoEvent stopVideo = videoService.createEvent("HOUSE-1", "VENT_STOP", "降温结束",
                log45.id, log45.time);
        log45.videoUrl = stopVideo.clipUrl;
        store.appendLog(log45);

        ExecutionLog log15 = historyLog(now.minusMinutes(15), "HOUSE-1", "RULE-001", "START",
                List.of(fan1, fan2),
                "温度 28.9℃ ≥ 阈值 28.0℃ 持续 60s",
                "启动 1#风机、2#风机（一档）",
                "回采电流 1.21A / 1.08A，运行状态正常", 1820);
        VideoEvent startVideo = videoService.createEvent("HOUSE-1", "HIGH_TEMP_VENT", "高温通风",
                log15.id, log15.time);
        log15.videoUrl = startVideo.clipUrl;
        store.appendLog(log15);
    }

    private ExecutionLog historyLog(LocalDateTime time, String houseId, String ruleId, String action,
                                    List<Device> devices, String trigger, String command,
                                    String detail, long elapsedMs) {
        Rule rule = store.rules.get(ruleId);
        ExecutionLog entry = new ExecutionLog(store.nextLogId(), store.nextTraceId(), time,
                houseId, store.houses.get(houseId));
        entry.ruleId = ruleId;
        entry.ruleName = rule == null ? null : rule.name;
        entry.action = action;
        entry.actionName = Labels.logAction(action);
        entry.trigger = trigger;
        entry.command = command;
        List<String> ids = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (Device device : devices) {
            ids.add(device.id);
            names.add(device.name);
        }
        entry.devices = ids;
        entry.deviceNames = names;
        entry.result = "SUCCESS";
        entry.resultName = Labels.result("SUCCESS");
        entry.detail = detail;
        entry.source = "AUTO";
        entry.sourceName = Labels.source("AUTO");
        entry.failover = false;
        entry.elapsedMs = elapsedMs;
        return entry;
    }

    private void seedAlarms(LocalDateTime now) {
        Alarm minor = new Alarm(store.nextAlarmId(), now.minusMinutes(20), "HOUSE-3", "3号猪舍");
        minor.deviceId = "DEV-FAN-006";
        minor.deviceName = "1#风机";
        minor.level = "MINOR";
        minor.levelName = Labels.alarmLevel("MINOR");
        minor.type = "OFFLINE";
        minor.typeName = Labels.alarmType("OFFLINE");
        minor.message = "3号猪舍风机通信延迟";
        minor.status = "OPEN";
        minor.statusName = Labels.alarmStatus("OPEN");
        minor.notifiedChannels = List.of("短信", "站内信");
        store.alarms.put(minor.id, minor);

        Alarm resolved = new Alarm(store.nextAlarmId(), now.minusHours(2), "HOUSE-2", "2号猪舍");
        resolved.deviceId = "DEV-PUMP-002";
        resolved.deviceName = "水帘泵";
        resolved.level = "MINOR";
        resolved.levelName = Labels.alarmLevel("MINOR");
        resolved.type = "OFFLINE";
        resolved.typeName = Labels.alarmType("OFFLINE");
        resolved.message = "2号猪舍水帘泵短时离线";
        resolved.status = "RESOLVED";
        resolved.statusName = Labels.alarmStatus("RESOLVED");
        resolved.notifiedChannels = List.of("短信", "站内信");
        resolved.resolvedAt = now.minusMinutes(110);
        store.alarms.put(resolved.id, resolved);
    }

    private void seedTelemetry(LocalDateTime now) {
        String clock = now.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
        for (String houseId : store.houses.keySet()) {
            HouseEnv env = store.env.get(houseId);
            if (env != null) {
                store.appendTelemetry(houseId,
                        new com.teamproject.monitor.model.TelemetryPoint(clock, env.temperature, env.humidity));
            }
        }
    }
}
