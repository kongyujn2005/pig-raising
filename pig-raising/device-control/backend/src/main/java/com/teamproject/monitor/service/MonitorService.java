package com.teamproject.monitor.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.teamproject.monitor.model.Alarm;
import com.teamproject.monitor.model.Device;
import com.teamproject.monitor.model.ExecutionLog;
import com.teamproject.monitor.model.HouseEnv;
import com.teamproject.monitor.model.TelemetryPoint;
import com.teamproject.monitor.store.DataStore;
import com.teamproject.monitor.support.ApiException;
import com.teamproject.monitor.support.FarmCatalog;
import com.teamproject.monitor.support.Labels;

/**
 * 监测快照与综合态势服务。
 */
@Service
public class MonitorService {

    private final DataStore store;
    private final AlarmService alarmService;
    private final AutoControlService autoControlService;

    public MonitorService(DataStore store, AlarmService alarmService,
                          AutoControlService autoControlService) {
        this.store = store;
        this.alarmService = alarmService;
        this.autoControlService = autoControlService;
    }

    public Map<String, Object> overview() {
        List<HouseEnv> houses = houses();

        List<ExecutionLog> recentLogs = new ArrayList<>();
        for (ExecutionLog entry : store.logs) {
            recentLogs.add(entry);
            if (recentLogs.size() >= 6) {
                break;
            }
        }

        List<Alarm> recentAlarms = alarmService.list(null, null);
        if (recentAlarms.size() > 5) {
            recentAlarms = new ArrayList<>(recentAlarms.subList(0, 5));
        }

        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("deviceCount", store.devices.size());
        totals.put("onlineCount", store.devices.values().stream()
                .filter(device -> "ONLINE".equals(device.status)).count());
        totals.put("faultCount", store.devices.values().stream()
                .filter(device -> "FAULT".equals(device.status)).count());
        totals.put("runningCount", store.devices.values().stream()
                .filter(device -> device.running).count());
        totals.put("activeAlarms", alarmService.activeCount());
        totals.put("ruleCount", store.rules.size());
        totals.put("unitCount", store.houses.size());
        totals.put("categoryCount", store.env.values().stream()
                .map(env -> env.category).filter(java.util.Objects::nonNull).distinct().count());
        totals.put("speciesCount", store.env.values().stream()
                .map(env -> env.species).filter(java.util.Objects::nonNull).distinct().count());
        totals.put("todayExecutions", store.logs.stream()
                .filter(entry -> entry.time != null && entry.time.toLocalDate().equals(LocalDate.now()))
                .count());
        totals.put("videoEvents", store.videoEvents.size());
        totals.put("alarmUnits", houses.stream()
                .filter(env -> "ALARM".equals(env.status)).count());
        totals.put("warningUnits", houses.stream()
                .filter(env -> "WARNING".equals(env.status)).count());
        totals.put("normalUnits", houses.stream()
                .filter(env -> "NORMAL".equals(env.status)).count());

        List<Map<String, Object>> deviceTypeStats = new ArrayList<>();
        for (String type : List.of("FAN", "PUMP", "AERATOR", "VALVE", "SENSOR", "CAMERA", "OTHER")) {
            List<Device> devices = store.devices.values().stream()
                    .filter(device -> type.equals(device.type))
                    .toList();
            if (devices.isEmpty()) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", type);
            item.put("name", Labels.deviceType(type));
            item.put("total", devices.size());
            item.put("online", devices.stream().filter(d -> "ONLINE".equals(d.status)).count());
            deviceTypeStats.add(item);
        }

        String trendHouse = store.houses.containsKey("HOUSE-1") ? "HOUSE-1"
                : store.houses.keySet().stream().findFirst().orElse("HOUSE-1");
        List<TelemetryPoint> trend = store.telemetryOf(trendHouse, 30);

        List<Map<String, Object>> categoryStats = new ArrayList<>();
        FarmCatalog.CATEGORY_NAMES.forEach((category, categoryName) -> {
            List<HouseEnv> units = houses.stream()
                    .filter(env -> category.equals(env.category))
                    .toList();
            if (units.isEmpty()) {
                return;
            }
            List<Device> devices = store.devices.values().stream()
                    .filter(device -> category.equals(device.category))
                    .toList();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("category", category);
            item.put("categoryName", categoryName);
            item.put("unitCount", units.size());
            item.put("speciesCount", units.stream().map(env -> env.species).distinct().count());
            item.put("deviceCount", devices.size());
            item.put("onlineCount", devices.stream()
                    .filter(device -> "ONLINE".equals(device.status)).count());
            item.put("alarmUnits", units.stream()
                    .filter(unit -> "ALARM".equals(unit.status)).count());
            item.put("warningUnits", units.stream()
                    .filter(unit -> "WARNING".equals(unit.status)).count());
            item.put("normalUnits", units.stream()
                    .filter(unit -> "NORMAL".equals(unit.status)).count());
            categoryStats.add(item);
        });

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totals", totals);
        result.put("houses", houses);
        result.put("recentLogs", recentLogs);
        result.put("recentAlarms", recentAlarms);
        result.put("deviceTypeStats", deviceTypeStats);
        result.put("categoryStats", categoryStats);
        result.put("trendHouse", trendHouse);
        result.put("trend", trend);
        return result;
    }

    public Map<String, Object> snapshot() {
        List<Device> devices = new ArrayList<>(store.devices.values());
        devices.sort(Comparator
                .comparing((Device device) -> device.type == null ? "" : device.type)
                .thenComparing(device -> device.id == null ? "" : device.id));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("houses", houses());
        result.put("devices", devices);
        return result;
    }

    public Map<String, Object> telemetry(String houseId) {
        String target = houseId == null || houseId.isBlank() ? "HOUSE-1" : houseId;
        String houseName = store.houses.get(target);
        if (houseName == null) {
            throw ApiException.notFound("猪舍不存在：" + target);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("houseId", target);
        result.put("houseName", houseName);
        result.put("points", store.telemetryOf(target, 90));
        return result;
    }

    public List<HouseEnv> houses() {
        List<HouseEnv> result = new ArrayList<>();
        for (String houseId : store.houses.keySet()) {
            HouseEnv env = store.env.get(houseId);
            if (env == null) {
                continue;
            }
            enrichStatus(env);
            result.add(env);
        }
        return result;
    }

    /** 统一健康口径：告警 > 传感器异常 > 传感器关注 > 正常，并生成可解释原因。 */
    private void enrichStatus(HouseEnv env) {
        List<Alarm> activeAlarms = store.alarms.values().stream()
                .filter(alarm -> env.houseId.equals(alarm.houseId))
                .filter(alarm -> "OPEN".equals(alarm.status) || "ACK".equals(alarm.status))
                .sorted(Comparator.comparing((Alarm alarm) ->
                        alarm.time == null ? java.time.LocalDateTime.MIN : alarm.time).reversed())
                .toList();
        List<String> alarmSensors = new ArrayList<>();
        List<String> warningSensors = new ArrayList<>();
        if (env.sensors != null) {
            for (com.teamproject.monitor.model.SensorReading sensor : env.sensors) {
                if ("ALARM".equals(sensor.status)) {
                    alarmSensors.add(sensor.name);
                } else if ("WARNING".equals(sensor.status)) {
                    warningSensors.add(sensor.name);
                }
            }
        }

        env.activeAlarmCount = activeAlarms.size();
        env.warningSensorCount = warningSensors.size();

        List<Device> devices = store.devices.values().stream()
                .filter(device -> env.houseId.equals(device.houseId))
                .toList();
        env.deviceCount = devices.size();
        env.onlineCount = (int) devices.stream()
                .filter(device -> "ONLINE".equals(device.status)).count();

        if (!activeAlarms.isEmpty()) {
            env.status = "ALARM";
            env.statusName = "告警";
            env.statusReason = "告警：" + activeAlarms.get(0).message;
        } else if (!alarmSensors.isEmpty()) {
            env.status = "ALARM";
            env.statusName = "告警";
            env.statusReason = "传感器异常：" + joinNames(alarmSensors);
        } else if (!warningSensors.isEmpty()) {
            env.status = "WARNING";
            env.statusName = "关注";
            env.statusReason = "指标关注：" + joinNames(warningSensors);
        } else {
            env.status = "NORMAL";
            env.statusName = "正常";
            env.statusReason = "全部指标正常";
        }
    }

    private String joinNames(List<String> names) {
        int limit = Math.min(2, names.size());
        String text = String.join("、", names.subList(0, limit));
        return names.size() > limit ? text + " 等 " + names.size() + " 项" : text;
    }
}
