package com.teamproject.monitor.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.teamproject.monitor.model.Device;
import com.teamproject.monitor.model.EngineStatus;
import com.teamproject.monitor.model.ExecutionLog;
import com.teamproject.monitor.model.HouseEnv;
import com.teamproject.monitor.model.Rule;
import com.teamproject.monitor.model.RuleRuntime;
import com.teamproject.monitor.model.SensorReading;
import com.teamproject.monitor.model.TelemetryPoint;
import com.teamproject.monitor.model.VideoEvent;
import com.teamproject.monitor.store.DataStore;
import com.teamproject.monitor.support.ApiException;
import com.teamproject.monitor.support.FarmCatalog;
import com.teamproject.monitor.support.Labels;

/**
 * 自动调控引擎：环境模拟、设备模拟、规则评估、指令执行、故障兜底与追溯。
 */
@Service
public class AutoControlService {

    private static final Logger log = LoggerFactory.getLogger(AutoControlService.class);

    private static final List<String> CRITICAL_CHANNELS = List.of("短信", "站内信", "语音电话");
    private static final List<String> MAJOR_CHANNELS = List.of("短信", "站内信");

    private final DataStore store;
    private final AlarmService alarmService;
    private final VideoService videoService;
    private final Random random = new Random();
    private final Map<String, RuleState> states = new ConcurrentHashMap<>();
    private final Map<String, Double> baselines = new ConcurrentHashMap<>();
    private final Map<String, Double> baselinesB = new ConcurrentHashMap<>();
    private final Map<String, Double> sensorBaselines = new ConcurrentHashMap<>();
    private final int intervalSeconds;

    private volatile long tickCount;
    private volatile LocalDateTime lastTickAt;

    public AutoControlService(DataStore store,
                              AlarmService alarmService,
                              VideoService videoService,
                              @Value("${simulation.tick-seconds:2}") int intervalSeconds) {
        this.store = store;
        this.alarmService = alarmService;
        this.videoService = videoService;
        this.intervalSeconds = intervalSeconds;
    }

    // ------------------------------------------------------------------ 引擎

    @Scheduled(fixedDelayString = "${simulation.tick-ms:2000}")
    public void tick() {
        synchronized (store.lock) {
            if (!store.isSeedDone()) {
                return;
            }
            LocalDateTime now = LocalDateTime.now();
            try {
                simulateEnvironment(now);
                simulateDevices();
                evaluateRules(now);
                tickCount++;
                lastTickAt = now;
            } catch (Exception ex) {
                log.error("自动调控引擎 tick 执行异常", ex);
            }
        }
    }

    private void simulateEnvironment(LocalDateTime now) {
        for (String houseId : store.houses.keySet()) {
            HouseEnv env = store.env.get(houseId);
            if (env == null) {
                continue;
            }
            double baseA = baselines.computeIfAbsent(houseId, key -> env.temperature);
            double baseB = baselinesB.computeIfAbsent(houseId, key -> env.humidity);

            long fans = countRunning(houseId, "FAN");
            long aerators = countRunning(houseId, "AERATOR");
            long valves = countRunning(houseId, "VALVE");
            boolean pump = store.devices.values().stream()
                    .anyMatch(d -> houseId.equals(d.houseId) && "PUMP".equals(d.type) && d.running);

            double targetA;
            double targetB;
            double noiseB;
            switch (env.category == null ? FarmCatalog.LIVESTOCK : env.category) {
                case FarmCatalog.AQUACULTURE -> {
                    targetA = baseA - (pump ? 0.4 : 0.0);
                    targetB = baseB + aerators * 0.9;
                    noiseB = 0.12;
                }
                case FarmCatalog.PLANTING -> {
                    targetA = baseA - fans * 0.45 - (pump ? 0.2 : 0.0);
                    targetB = baseB + valves * 3.6;
                    noiseB = 0.8;
                }
                default -> {
                    targetA = baseA - fans * 0.55 - (pump ? 0.6 : 0.0);
                    targetB = baseB - (fans > 0 ? 6.0 : 0.0);
                    noiseB = 0.8;
                }
            }
            targetA = Math.max(targetA, baseA - 3.5);

            double deltaA = (targetA - env.temperature) * 0.06 + (random.nextDouble() * 0.12 - 0.06);
            env.temperature = round1(clamp(env.temperature + deltaA,
                    categoryMinA(env.category), categoryMaxA(env.category)));

            double deltaB = (targetB - env.humidity) * 0.05 + (random.nextDouble() * noiseB - noiseB / 2);
            env.humidity = round1(clamp(env.humidity + deltaB,
                    categoryMinB(env.category), categoryMaxB(env.category)));
            env.updatedAt = now;

            updateSensors(env, houseId);

            store.appendTelemetry(houseId,
                    new TelemetryPoint(now.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")),
                            env.temperature, env.humidity));
        }
    }

    private void updateSensors(HouseEnv env, String houseId) {
        if (env.sensors == null) {
            return;
        }
        for (SensorReading sensor : env.sensors) {
            double value;
            if (sensor.code.equals(primaryACode(env.category))) {
                value = env.temperature;
            } else if (sensor.code.equals(primaryBCode(env.category))) {
                value = env.humidity;
            } else {
                double base = sensorBaselines.computeIfAbsent(houseId + ":" + sensor.code,
                        key -> sensor.value);
                double noise = sensorNoise(sensor.code);
                value = sensor.value + (base - sensor.value) * 0.03
                        + (random.nextDouble() * noise - noise / 2);
            }
            sensor.value = normalizeSensorValue(sensor.code, value);
            sensor.status = FarmCatalog.sensorStatus(sensor.code, sensor.value);
            sensor.statusName = FarmCatalog.statusName(sensor.status);
        }
    }

    private double sensorNoise(String code) {
        return switch (code) {
            case "light" -> 800;
            case "co2" -> 40;
            case "ph", "soilPh" -> 0.08;
            case "ec" -> 0.06;
            case "salinity" -> 0.3;
            default -> 0.16;
        };
    }

    private double normalizeSensorValue(String code, double value) {
        return switch (code) {
            case "light", "co2" -> Math.round(Math.max(0, value));
            case "ph", "soilPh" -> round2(clamp(value, 4, 10));
            default -> round1(Math.max(0, value));
        };
    }

    private double categoryMinA(String category) {
        return FarmCatalog.AQUACULTURE.equals(category) ? 5 : 5;
    }

    private double categoryMaxA(String category) {
        return FarmCatalog.AQUACULTURE.equals(category) ? 36 : 40;
    }

    private double categoryMinB(String category) {
        return switch (category == null ? "" : category) {
            case FarmCatalog.AQUACULTURE -> 0.5;
            case FarmCatalog.PLANTING -> 25;
            default -> 30;
        };
    }

    private double categoryMaxB(String category) {
        return FarmCatalog.AQUACULTURE.equals(category) ? 14 : 95;
    }

    private void simulateDevices() {
        for (Device device : store.devices.values()) {
            if ("ONLINE".equals(device.status)) {
                if (device.running) {
                    if ("FAN".equals(device.type)) {
                        device.current = round2(0.9 + random.nextDouble() * 0.5);
                    } else if ("PUMP".equals(device.type)) {
                        device.current = round2(1.0 + random.nextDouble() * 0.6);
                    } else {
                        device.current = round2(0.2 + random.nextDouble() * 0.3);
                    }
                } else {
                    device.current = 0;
                }
                device.health = (int) clamp(device.health + random.nextInt(3) - 1, 60, 100);
            } else {
                device.running = false;
                device.level = 0;
                device.current = 0;
            }
        }
    }

    private void evaluateRules(LocalDateTime now) {
        Set<String> actedHouses = new HashSet<>();
        for (Rule rule : sortedRules()) {
            RuleState st = states.computeIfAbsent(rule.id, key -> new RuleState());
            if (!Boolean.TRUE.equals(rule.enabled)) {
                st.state = "DISABLED";
                st.pendingSeconds = 0;
                st.stopPendingSeconds = 0;
                continue;
            }
            HouseEnv env = store.env.get(rule.houseId);
            if (env == null) {
                st.state = "DISABLED";
                continue;
            }
            if (env.locked) {
                st.state = "PAUSED";
                st.pendingSeconds = 0;
                st.stopPendingSeconds = 0;
                st.conditionMet = false;
                continue;
            }
            if (!inEffectiveWindow(rule, now.toLocalTime())) {
                st.state = "IDLE";
                st.pendingSeconds = 0;
                st.stopPendingSeconds = 0;
                st.conditionMet = false;
                continue;
            }
            // 分级仲裁：应急自动规则生效期间，常规自动规则让行，避免降档或指令冲突
            if (!"EMERGENCY".equals(rule.priority)
                    && (actedHouses.contains(rule.houseId) || hasActiveEmergency(rule.houseId))) {
                st.state = st.active ? "RUNNING" : "LISTENING";
                st.pendingSeconds = 0;
                st.stopPendingSeconds = 0;
                continue;
            }

            double value = metricValue(rule, env);
            st.currentValue = value;
            st.conditionMet = compare(value, rule.operator, rule.threshold);
            int cooldown = cooldownRemaining(rule, st, now);

            if (st.active) {
                if (stopHit(rule, value)) {
                    st.stopPendingSeconds += intervalSeconds;
                    if (st.stopPendingSeconds >= rule.debounceSeconds && cooldown <= 0) {
                        executeStop(rule, env, value, now);
                        st.active = false;
                        st.lastActionAt = now;
                        st.pendingSeconds = 0;
                        st.stopPendingSeconds = 0;
                        st.state = "EXECUTING";
                    } else {
                        st.state = "DEBOUNCING";
                    }
                } else {
                    st.stopPendingSeconds = 0;
                    st.state = "RUNNING";
                }
            } else {
                if (st.conditionMet) {
                    st.pendingSeconds += intervalSeconds;
                    if (st.pendingSeconds >= rule.debounceSeconds && cooldown <= 0) {
                        executeStart(rule, env, value, now);
                        st.active = true;
                        st.lastActionAt = now;
                        st.pendingSeconds = 0;
                        st.stopPendingSeconds = 0;
                        st.state = "EXECUTING";
                        if ("EMERGENCY".equals(rule.priority)) {
                            actedHouses.add(rule.houseId);
                        }
                    } else {
                        st.state = cooldown > 0 ? "COOLDOWN" : "DEBOUNCING";
                    }
                } else {
                    st.pendingSeconds = 0;
                    st.state = cooldown > 0 ? "COOLDOWN" : "LISTENING";
                }
            }
        }
    }

    private boolean hasActiveEmergency(String houseId) {
        for (Rule r : store.rules.values()) {
            if (houseId.equals(r.houseId)
                    && "EMERGENCY".equals(r.priority)
                    && Boolean.TRUE.equals(r.enabled)) {
                RuleState s = states.get(r.id);
                if (s != null && s.active) {
                    return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ 指令执行

    private void executeStart(Rule rule, HouseEnv env, double value, LocalDateTime now) {
        String primaryType = primaryTypeOf(rule.action);
        List<Device> primaries = devicesOfHouse(rule.houseId, primaryType);
        List<Device> selected = new ArrayList<>();
        List<String> failoverNotes = new ArrayList<>();
        List<Device> unavailable = new ArrayList<>();

        for (Device device : primaries) {
            if (selected.size() >= rule.fanCount) {
                break;
            }
            if (selected.contains(device)) {
                continue;
            }
            if ("ONLINE".equals(device.status)) {
                selected.add(device);
                continue;
            }
            Device backup = findBackup(device, selected);
            if (backup != null) {
                selected.add(backup);
                failoverNotes.add(device.name + "不可用，已切换 " + backup.name + "执行");
            } else {
                unavailable.add(device);
            }
        }
        if (selected.size() < rule.fanCount) {
            for (Device device : primaries) {
                if (selected.size() >= rule.fanCount) {
                    break;
                }
                if (!selected.contains(device) && "ONLINE".equals(device.status)) {
                    selected.add(device);
                }
            }
        }

        Device pump = rule.startPump ? choosePump(rule.houseId) : null;
        if (pump != null && !selected.contains(pump)) {
            selected.add(pump);
        }

        boolean hasPrimary = selected.stream().anyMatch(d -> primaryType.equals(d.type));
        if (!hasPrimary) {
            writeStartFailure(rule, env, value, now);
            return;
        }

        boolean failover = !failoverNotes.isEmpty();
        for (Device device : selected) {
            device.running = true;
            if ("FAN".equals(device.type) || "AERATOR".equals(device.type)) {
                device.level = clamp(rule.fanLevel, 0, 2);
                device.current = round2(1.0 + random.nextDouble() * 0.4);
            } else if ("PUMP".equals(device.type) || "VALVE".equals(device.type)) {
                device.current = round2(1.1 + random.nextDouble() * 0.4);
            } else {
                device.current = round2(0.2 + random.nextDouble() * 0.2);
            }
        }

        ExecutionLog logEntry = new ExecutionLog(store.nextLogId(), store.nextTraceId(), now,
                rule.houseId, env.houseName);
        logEntry.ruleId = rule.id;
        logEntry.ruleName = rule.name;
        logEntry.action = "START";
        logEntry.actionName = Labels.logAction("START");
        logEntry.trigger = startTrigger(rule, value);
        logEntry.command = startCommand(rule, selected)
                + (failoverNotes.isEmpty() ? "" : "；" + String.join("；", failoverNotes));
        logEntry.devices = selected.stream().map(d -> d.id).collect(Collectors.toList());
        logEntry.deviceNames = selected.stream().map(d -> d.name).collect(Collectors.toList());
        logEntry.result = failover ? "FAILOVER" : "SUCCESS";
        logEntry.resultName = Labels.result(logEntry.result);
        logEntry.detail = successDetail(selected);
        logEntry.source = "AUTO";
        logEntry.sourceName = Labels.source("AUTO");
        logEntry.failover = failover;
        logEntry.elapsedMs = 800 + random.nextInt(1801);

        String eventType = videoTypeOf(rule.action);
        VideoEvent video = videoService.createEvent(rule.houseId, eventType,
                Labels.videoEvent(eventType), logEntry.id, now);
        logEntry.videoUrl = video.clipUrl;
        store.appendLog(logEntry);

        rule.hitCount++;
        rule.lastHitAt = now;

        if (failover && !unavailable.isEmpty()) {
            Device faulty = unavailable.get(0);
            alarmService.create(rule.houseId, faulty, "MAJOR", "DEVICE_FAULT", failoverNotes.get(0),
                    MAJOR_CHANNELS);
        }
    }

    private void writeStartFailure(Rule rule, HouseEnv env, double value, LocalDateTime now) {
        ExecutionLog logEntry = new ExecutionLog(store.nextLogId(), store.nextTraceId(), now,
                rule.houseId, env.houseName);
        logEntry.ruleId = rule.id;
        logEntry.ruleName = rule.name;
        logEntry.action = "START";
        logEntry.actionName = Labels.logAction("START");
        logEntry.trigger = startTrigger(rule, value);
        logEntry.command = startCommandText(rule);
        logEntry.devices = List.of();
        logEntry.deviceNames = List.of();
        logEntry.result = "FAILED";
        logEntry.resultName = Labels.result("FAILED");
        logEntry.detail = "该监控单元无在线可用的" + Labels.deviceType(primaryTypeOf(rule.action))
                + "，指令未下发";
        logEntry.source = "AUTO";
        logEntry.sourceName = Labels.source("AUTO");
        logEntry.failover = false;
        logEntry.elapsedMs = 600 + random.nextInt(900);
        store.appendLog(logEntry);

        alarmService.create(rule.houseId, null, "CRITICAL", "EXEC_FAIL",
                "无可用" + Labels.deviceType(primaryTypeOf(rule.action)) + "，调控目标未达成",
                CRITICAL_CHANNELS);
    }

    private void executeStop(Rule rule, HouseEnv env, double value, LocalDateTime now) {
        List<Device> stopped = new ArrayList<>();
        List<String> stopTypes = List.of("FAN", "PUMP", "AERATOR", "VALVE");
        for (Device device : devicesOfHouse(rule.houseId, null)) {
            if (device.running && stopTypes.contains(device.type)) {
                device.running = false;
                device.level = 0;
                device.current = 0;
                stopped.add(device);
            }
        }

        ExecutionLog logEntry = new ExecutionLog(store.nextLogId(), store.nextTraceId(), now,
                rule.houseId, env.houseName);
        logEntry.ruleId = rule.id;
        logEntry.ruleName = rule.name;
        logEntry.action = "STOP";
        logEntry.actionName = Labels.logAction("STOP");
        logEntry.trigger = String.format("%s %.1f%s 达到停止阈值 %.1f%s",
                Labels.metric(rule.metric), value, Labels.metricUnit(rule.metric),
                rule.stopThreshold, Labels.metricUnit(rule.metric));
        logEntry.command = "关停全部执行机构";
        logEntry.devices = stopped.stream().map(d -> d.id).collect(Collectors.toList());
        logEntry.deviceNames = stopped.stream().map(d -> d.name).collect(Collectors.toList());
        logEntry.result = "SUCCESS";
        logEntry.resultName = Labels.result("SUCCESS");
        logEntry.detail = "执行设备已全部停机，电流归零";
        logEntry.source = "AUTO";
        logEntry.sourceName = Labels.source("AUTO");
        logEntry.failover = false;
        logEntry.elapsedMs = 600 + random.nextInt(1201);

        String eventType = "VENT_STOP";
        VideoEvent video = videoService.createEvent(rule.houseId, eventType,
                Labels.videoEvent(eventType), logEntry.id, now);
        logEntry.videoUrl = video.clipUrl;
        store.appendLog(logEntry);
    }

    /**
     * 设备故障联动：同舍存在已生效规则时立即切换在线备用设备。
     */
    public void handleDeviceFault(String deviceId) {
        synchronized (store.lock) {
            Device faulty = store.devices.get(deviceId);
            if (faulty == null) {
                return;
            }
            if (!List.of("FAN", "PUMP", "AERATOR", "VALVE").contains(faulty.type)) {
                return;
            }
            HouseEnv env = store.env.get(faulty.houseId);
            if (env == null) {
                return;
            }
            Rule activeRule = sortedRules().stream()
                    .filter(rule -> faulty.houseId.equals(rule.houseId))
                    .filter(rule -> Boolean.TRUE.equals(rule.enabled))
                    .filter(rule -> {
                        RuleState st = states.get(rule.id);
                        return st != null && st.active;
                    })
                    .findFirst()
                    .orElse(null);
            if (activeRule == null) {
                return;
            }

            Device backup = findBackupForFault(faulty);
            if (backup == null) {
                alarmService.create(faulty.houseId, faulty, "CRITICAL", "EXEC_FAIL",
                        "无可用备用设备，调控能力受限", CRITICAL_CHANNELS);
                return;
            }

            backup.running = true;
            if (backup.level == 0) {
                backup.level = clamp(activeRule.fanLevel, 0, 2);
            }
            backup.current = round2(1.0 + random.nextDouble() * 0.3);

            LocalDateTime now = LocalDateTime.now();
            ExecutionLog logEntry = new ExecutionLog(store.nextLogId(), store.nextTraceId(), now,
                    faulty.houseId, env.houseName);
            logEntry.ruleId = activeRule.id;
            logEntry.ruleName = activeRule.name;
            logEntry.action = "FAILOVER";
            logEntry.actionName = Labels.logAction("FAILOVER");
            logEntry.trigger = "设备故障：" + faulty.name;
            logEntry.command = "切换至 " + backup.name + " 运行";
            logEntry.devices = List.of(backup.id);
            logEntry.deviceNames = List.of(backup.name);
            logEntry.result = "FAILOVER";
            logEntry.resultName = Labels.result("FAILOVER");
            logEntry.detail = "主用设备故障，已切换备用设备，调控目标不中断";
            logEntry.source = "AUTO";
            logEntry.sourceName = Labels.source("AUTO");
            logEntry.failover = true;
            logEntry.elapsedMs = 500 + random.nextInt(1201);

            VideoEvent video = videoService.createEvent(faulty.houseId, "FAULT", "故障取证",
                    logEntry.id, now);
            logEntry.videoUrl = video.clipUrl;
            store.appendLog(logEntry);

            alarmService.create(faulty.houseId, faulty, "MAJOR", "DEVICE_FAULT",
                    faulty.name + "不可用，已切换 " + backup.name + " 执行", MAJOR_CHANNELS);
        }
    }

    // ------------------------------------------------------------------ 查询

    public Map<String, Object> status() {
        List<RuleRuntime> runtimes = new ArrayList<>();
        for (Rule rule : sortedRules()) {
            runtimes.add(buildRuntime(rule));
        }

        List<Map<String, Object>> houses = new ArrayList<>();
        for (String houseId : store.houses.keySet()) {
            HouseEnv env = store.env.get(houseId);
            if (env == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("houseId", houseId);
            item.put("houseName", env.houseName);
            item.put("category", env.category);
            item.put("categoryName", env.categoryName);
            item.put("species", env.species);
            item.put("speciesName", env.speciesName);
            item.put("metricAName", env.metricAName);
            item.put("metricAUnit", env.metricAUnit);
            item.put("metricBName", env.metricBName);
            item.put("metricBUnit", env.metricBUnit);
            item.put("temperature", env.temperature);
            item.put("humidity", env.humidity);
            item.put("locked", env.locked);
            item.put("autoStatus", env.locked ? "人工锁定" : "自动运行");
            item.put("runningDevices", countRunning(houseId));
            item.put("totalDevices", countAll(houseId));
            houses.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("engine", new EngineStatus(true, tickCount, lastTickAt, intervalSeconds));
        result.put("rules", runtimes);
        result.put("houses", houses);
        return result;
    }

    public List<ExecutionLog> logs(int limit) {
        int size = Math.max(1, limit);
        List<ExecutionLog> result = new ArrayList<>();
        for (ExecutionLog entry : store.logs) {
            result.add(entry);
            if (result.size() >= size) {
                break;
            }
        }
        return result;
    }

    public Map<String, Object> trace(String logId) {
        ExecutionLog entry = store.logs.stream()
                .filter(item -> item.id.equals(logId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("执行日志不存在：" + logId));

        LocalDateTime base = entry.time == null ? LocalDateTime.now() : entry.time;
        List<Map<String, Object>> steps = new ArrayList<>();

        steps.add(step(base, "设备在线监测", "触发", entry.trigger, "ok"));
        steps.add(step(base.plusSeconds(1), "自动调控联动", "规则命中与优先级",
                String.format("规则 %s（%s）命中，进入指令编排", entry.ruleName,
                        rulePriorityName(entry.ruleId)), "ok"));
        steps.add(step(base.plusSeconds(2), "边缘网关", "指令下发", entry.command,
                "FAILED".equals(entry.result) ? "error" : "ok"));
        steps.add(step(base.plusSeconds(3), "设备在线监测", "回采校验", entry.detail,
                "FAILED".equals(entry.result) ? "error" : "ok"));
        if (entry.failover || "FAILED".equals(entry.result)) {
            steps.add(step(base.plusSeconds(4), "设备故障告警", "兜底告警",
                    "FAILED".equals(entry.result)
                            ? "无可用执行设备，已生成严重告警并通知运维"
                            : "主用设备异常，已生成重要告警并切换备用设备",
                    "FAILED".equals(entry.result) ? "error" : "warn"));
        }
        steps.add(step(base.plusSeconds(5), "视频监控联动", "录像留痕",
                entry.videoUrl == null ? "未生成联动录像" : "联动录像已生成：" + entry.videoUrl,
                entry.videoUrl == null ? "warn" : "ok"));
        steps.add(step(base.plusSeconds(6), "自动调控联动", "归档",
                "执行耗时 " + entry.elapsedMs + " ms，日志已归档", "ok"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("log", entry);
        result.put("steps", steps);
        return result;
    }

    public Map<String, Object> simulate(String houseId, Double temperature, String metric,
                                        Double value) {
        if (houseId == null || houseId.isBlank()) {
            throw ApiException.badRequest("houseId 不能为空");
        }
        double target = value != null ? value : temperature == null ? Double.NaN : temperature;
        if (Double.isNaN(target)) {
            throw ApiException.badRequest("模拟值不能为空");
        }
        synchronized (store.lock) {
            HouseEnv env = store.env.get(houseId);
            if (env == null) {
                throw ApiException.notFound("监控单元不存在：" + houseId);
            }
            String targetMetric = metric == null || metric.isBlank() ? "temperature" : metric;
            applySimulatedValue(env, targetMetric, target);
            env.updatedAt = LocalDateTime.now();
            store.appendTelemetry(houseId,
                    new TelemetryPoint(LocalDateTime.now().format(
                            java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")),
                            env.temperature, env.humidity));
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("house", env);
            return result;
        }
    }

    private void applySimulatedValue(HouseEnv env, String metric, double value) {
        switch (metric) {
            case "humidity" -> {
                env.humidity = round1(value);
                syncSensor(env, primaryBCode(env.category), env.humidity);
            }
            case "dissolvedOxygen", "soilMoisture" -> {
                env.humidity = round1(value);
                syncSensor(env, metric, value);
            }
            case "temperature" -> {
                env.temperature = round1(value);
                syncSensor(env, primaryACode(env.category), env.temperature);
            }
            case "airTemp", "waterTemp", "soilTemp" -> {
                boolean isPrimary = metric.equals(primaryACode(env.category));
                if (isPrimary) {
                    env.temperature = round1(value);
                }
                syncSensor(env, metric, value);
            }
            default -> syncSensor(env, metric, value);
        }
    }

    private String primaryACode(String category) {
        return switch (category == null ? "" : category) {
            case FarmCatalog.AQUACULTURE -> "waterTemp";
            case FarmCatalog.PLANTING -> "soilTemp";
            default -> "airTemp";
        };
    }

    private String primaryBCode(String category) {
        return switch (category == null ? "" : category) {
            case FarmCatalog.AQUACULTURE -> "dissolvedOxygen";
            case FarmCatalog.PLANTING -> "soilMoisture";
            default -> "airHumidity";
        };
    }

    private void syncSensor(HouseEnv env, String code, double value) {
        if (env.sensors == null) {
            return;
        }
        for (SensorReading reading : env.sensors) {
            if (code.equals(reading.code)) {
                reading.value = normalizeSensorValue(code, value);
                reading.status = FarmCatalog.sensorStatus(code, reading.value);
                reading.statusName = FarmCatalog.statusName(reading.status);
            }
        }
    }

    // ------------------------------------------------------------------ 内部方法

    private RuleRuntime buildRuntime(Rule rule) {
        RuleState st = states.computeIfAbsent(rule.id, key -> new RuleState());
        HouseEnv env = store.env.get(rule.houseId);

        RuleRuntime runtime = new RuleRuntime();
        runtime.ruleId = rule.id;
        runtime.ruleName = rule.name;
        runtime.houseId = rule.houseId;
        runtime.houseName = rule.houseName;
        runtime.category = rule.category;
        runtime.categoryName = rule.categoryName;
        runtime.species = rule.species;
        runtime.speciesName = rule.speciesName;
        runtime.metric = rule.metric;
        runtime.metricName = Labels.metric(rule.metric);
        runtime.metricUnit = Labels.metricUnit(rule.metric);
        runtime.enabled = Boolean.TRUE.equals(rule.enabled);
        runtime.priority = rule.priority;
        runtime.priorityName = rule.priorityName;
        runtime.threshold = rule.threshold;
        runtime.lastActionAt = st.lastActionAt;
        runtime.active = st.active;

        String state;
        if (!Boolean.TRUE.equals(rule.enabled)) {
            state = "DISABLED";
        } else if (env != null && env.locked) {
            state = "PAUSED";
        } else {
            state = st.state;
        }
        runtime.state = state;
        runtime.stateName = Labels.ruleState(state);
        runtime.conditionMet = st.conditionMet;
        runtime.currentValue = st.currentValue != 0 || env == null ? st.currentValue
                : (env == null ? 0 : metricValue(rule, env));
        runtime.cooldownRemaining = cooldownRemaining(rule, st, LocalDateTime.now());
        runtime.pendingSeconds = st.active ? st.stopPendingSeconds : st.pendingSeconds;
        int debounce = Math.max(1, rule.debounceSeconds);
        if (st.active) {
            runtime.debounceProgress = st.stopPendingSeconds > 0
                    ? Math.min(100, st.stopPendingSeconds * 100 / debounce) : 100;
        } else {
            runtime.debounceProgress = Math.min(100, st.pendingSeconds * 100 / debounce);
        }
        return runtime;
    }

    private Map<String, Object> step(LocalDateTime time, String module, String title, String detail,
                                     String status) {
        Map<String, Object> step = new LinkedHashMap<>();
        step.put("time", time);
        step.put("module", module);
        step.put("title", title);
        step.put("detail", detail);
        step.put("status", status);
        return step;
    }

    private String rulePriorityName(String ruleId) {
        Rule rule = store.rules.get(ruleId);
        return rule == null ? "常规" : rule.priorityName;
    }

    private int cooldownRemaining(Rule rule, RuleState st, LocalDateTime now) {
        if (st.lastActionAt == null) {
            return 0;
        }
        long elapsed = Duration.between(st.lastActionAt, now).getSeconds();
        return (int) Math.max(0, rule.minIntervalSeconds - elapsed);
    }

    private List<Rule> sortedRules() {
        List<Rule> rules = new ArrayList<>(store.rules.values());
        rules.sort(Comparator
                .comparing((Rule rule) -> "EMERGENCY".equals(rule.priority) ? 0 : 1)
                .thenComparing(rule -> rule.id == null ? "" : rule.id));
        return rules;
    }

    private List<Device> devicesOfHouse(String houseId, String type) {
        List<Device> result = new ArrayList<>();
        for (Device device : store.devices.values()) {
            if (Objects.equals(houseId, device.houseId) && (type == null || type.equals(device.type))) {
                result.add(device);
            }
        }
        result.sort(Comparator
                .comparing((Device device) -> device.isBackup ? 1 : 0)
                .thenComparing(device -> device.id == null ? "" : device.id));
        return result;
    }

    private Device choosePump(String houseId) {
        return devicesOfHouse(houseId, "PUMP").stream()
                .filter(device -> "ONLINE".equals(device.status))
                .findFirst()
                .orElse(null);
    }

    private Device findBackup(Device faulty, List<Device> selected) {
        if (faulty.backupId != null && !faulty.backupId.isBlank()) {
            Device backup = store.devices.get(faulty.backupId);
            if (backup != null && "ONLINE".equals(backup.status) && !selected.contains(backup)) {
                return backup;
            }
        }
        return devicesOfHouse(faulty.houseId, faulty.type).stream()
                .filter(device -> !device.id.equals(faulty.id))
                .filter(device -> "ONLINE".equals(device.status))
                .filter(device -> !selected.contains(device))
                .findFirst()
                .orElse(null);
    }

    private Device findBackupForFault(Device faulty) {
        if (faulty.backupId != null && !faulty.backupId.isBlank()) {
            Device backup = store.devices.get(faulty.backupId);
            if (backup != null && "ONLINE".equals(backup.status)) {
                return backup;
            }
        }
        return devicesOfHouse(faulty.houseId, faulty.type).stream()
                .filter(device -> !device.id.equals(faulty.id))
                .filter(device -> "ONLINE".equals(device.status))
                .findFirst()
                .orElse(null);
    }

    private boolean inEffectiveWindow(Rule rule, LocalTime time) {
        LocalTime start = parseTime(rule.effectiveStart, LocalTime.MIN);
        LocalTime end = parseTime(rule.effectiveEnd, LocalTime.of(23, 59));
        if (start.equals(end)) {
            return true;
        }
        if (start.isBefore(end)) {
            return !time.isBefore(start) && !time.isAfter(end);
        }
        return !time.isBefore(start) || !time.isAfter(end);
    }

    private LocalTime parseTime(String value, LocalTime fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return LocalTime.parse(value);
        } catch (DateTimeParseException ex) {
            return fallback;
        }
    }

    private boolean compare(double value, String operator, double threshold) {
        if (operator == null) {
            return false;
        }
        return switch (operator) {
            case ">=" -> value >= threshold;
            case "<=" -> value <= threshold;
            case ">" -> value > threshold;
            case "<" -> value < threshold;
            default -> false;
        };
    }

    private String startTrigger(Rule rule, double value) {
        return String.format("%s %.1f%s %s 阈值 %.1f%s 持续 %ds",
                Labels.metric(rule.metric), value, Labels.metricUnit(rule.metric),
                Labels.operatorText(rule.operator), rule.threshold,
                Labels.metricUnit(rule.metric), rule.debounceSeconds);
    }

    private String startCommand(Rule rule, List<Device> selected) {
        String names = selected.stream().map(device -> device.name).collect(Collectors.joining("、"));
        String action = rule.action == null ? "START_FAN" : rule.action;
        return switch (action) {
            case "START_AERATOR" -> "启动增氧机组 " + names
                    + (rule.startPump ? "，联动换水泵" : "");
            case "START_IRRIGATION" -> "开启灌溉阀 " + names + "，按墒情补水";
            default -> "启动 " + names + "（" + Labels.fanLevel(rule.fanLevel) + "）";
        };
    }

    private String startCommandText(Rule rule) {
        String action = rule.action == null ? "START_FAN" : rule.action;
        return switch (action) {
            case "START_AERATOR" -> "启动增氧机组（" + Labels.fanLevel(rule.fanLevel) + "）";
            case "START_IRRIGATION" -> "开启灌溉阀补水";
            default -> "启动风机（" + Labels.fanLevel(rule.fanLevel) + "）";
        };
    }

    private String primaryTypeOf(String action) {
        if ("START_AERATOR".equals(action)) {
            return "AERATOR";
        }
        if ("START_IRRIGATION".equals(action)) {
            return "VALVE";
        }
        return "FAN";
    }

    private String videoTypeOf(String action) {
        if ("START_AERATOR".equals(action)) {
            return "LOW_OXYGEN";
        }
        if ("START_IRRIGATION".equals(action)) {
            return "IRRIGATION";
        }
        return "HIGH_TEMP_VENT";
    }

    /** 读取规则指标当前值：主指标 + 各传感器编码。 */
    private double metricValue(Rule rule, HouseEnv env) {
        String metric = rule.metric == null ? "temperature" : rule.metric;
        return switch (metric) {
            case "temperature" -> env.temperature;
            case "humidity" -> env.humidity;
            case "airTemp" -> sensorValue(env, "airTemp", env.temperature);
            case "airHumidity" -> sensorValue(env, "airHumidity", env.humidity);
            case "waterTemp" -> sensorValue(env, "waterTemp", env.temperature);
            case "dissolvedOxygen" -> sensorValue(env, "dissolvedOxygen", env.humidity);
            case "soilTemp" -> sensorValue(env, "soilTemp", env.temperature);
            case "soilMoisture" -> sensorValue(env, "soilMoisture", env.humidity);
            default -> sensorValue(env, metric, env.temperature);
        };
    }

    private double sensorValue(HouseEnv env, String code, double fallback) {
        if (env.sensors != null) {
            for (SensorReading reading : env.sensors) {
                if (code.equals(reading.code)) {
                    return reading.value;
                }
            }
        }
        return fallback;
    }

    /** 停止条件按运算符方向判定：高值触发规则回落到阈值以下停止，低值触发规则回升到阈值以上停止。 */
    private boolean stopHit(Rule rule, double value) {
        if ("<=".equals(rule.operator) || "<".equals(rule.operator)) {
            return value >= rule.stopThreshold;
        }
        return value <= rule.stopThreshold;
    }

    private String successDetail(List<Device> selected) {
        String currents = selected.stream()
                .map(device -> String.format("%.2fA", device.current))
                .collect(Collectors.joining(" / "));
        return "回采电流 " + currents + "，运行状态正常";
    }

    private long countRunning(String houseId) {
        return store.devices.values().stream()
                .filter(device -> houseId.equals(device.houseId) && device.running)
                .count();
    }

    private long countRunning(String houseId, String type) {
        return store.devices.values().stream()
                .filter(device -> houseId.equals(device.houseId) && type.equals(device.type)
                        && device.running)
                .count();
    }

    private long countAll(String houseId) {
        return store.devices.values().stream()
                .filter(device -> houseId.equals(device.houseId))
                .count();
    }

    private static double round1(double value) {
        return Math.round(value * 10d) / 10d;
    }

    private static double round2(double value) {
        return Math.round(value * 100d) / 100d;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static class RuleState {
        int pendingSeconds;
        int stopPendingSeconds;
        LocalDateTime lastActionAt;
        boolean active;
        boolean conditionMet;
        double currentValue;
        String state = "LISTENING";
    }
}
