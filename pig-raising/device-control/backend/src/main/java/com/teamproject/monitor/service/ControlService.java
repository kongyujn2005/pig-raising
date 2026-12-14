package com.teamproject.monitor.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.teamproject.monitor.model.Device;
import com.teamproject.monitor.model.ExecutionLog;
import com.teamproject.monitor.model.HouseEnv;
import com.teamproject.monitor.model.VideoEvent;
import com.teamproject.monitor.store.DataStore;
import com.teamproject.monitor.support.ApiException;
import com.teamproject.monitor.support.Labels;

/**
 * 远程控制与人工接管服务。
 */
@Service
public class ControlService {

    private final DataStore store;
    private final VideoService videoService;

    public ControlService(DataStore store, VideoService videoService) {
        this.store = store;
        this.videoService = videoService;
    }

    public Map<String, Object> state() {
        List<Map<String, Object>> houses = new ArrayList<>();
        for (String houseId : store.houses.keySet()) {
            HouseEnv env = store.env.get(houseId);
            if (env == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("houseId", env.houseId);
            item.put("houseName", env.houseName);
            item.put("locked", env.locked);
            item.put("lockedBy", env.lockedBy);
            item.put("lockedAt", env.lockedAt);
            item.put("lockReason", env.lockReason);
            item.put("mode", env.mode);
            houses.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operator", "admin");
        result.put("houses", houses);
        return result;
    }

    public Map<String, Object> manual(List<String> deviceIds, String action, Integer level,
                                      String operator, String reason) {
        synchronized (store.lock) {
            if (deviceIds == null || deviceIds.isEmpty()) {
                throw ApiException.badRequest("请选择需要控制的设备");
            }
            if (!"START".equals(action) && !"STOP".equals(action)) {
                throw ApiException.badRequest("action 仅支持 START 或 STOP");
            }
            String operatorName = operator == null || operator.isBlank() ? "admin" : operator;
            String reasonText = reason == null || reason.isBlank() ? "人工远程控制" : reason;
            int targetLevel = level == null ? 1 : Math.max(0, Math.min(2, level));

            List<ExecutionLog> created = new ArrayList<>();
            Set<String> lockedHouses = new LinkedHashSet<>();
            LocalDateTime now = LocalDateTime.now();

            for (String deviceId : deviceIds) {
                Device device = store.devices.get(deviceId);
                if (device == null) {
                    continue;
                }
                String actionCode = "START".equals(action) ? "MANUAL_START" : "MANUAL_STOP";
                boolean failed = "FAULT".equals(device.status) || "OFFLINE".equals(device.status);

                ExecutionLog entry = new ExecutionLog(store.nextLogId(), store.nextTraceId(), now,
                        device.houseId, device.houseName);
                entry.action = actionCode;
                entry.actionName = Labels.logAction(actionCode);
                entry.trigger = reasonText;
                entry.devices = List.of(device.id);
                entry.deviceNames = List.of(device.name);
                entry.source = "MANUAL";
                entry.sourceName = Labels.source("MANUAL");

                if (failed) {
                    entry.command = "人工" + ("START".equals(action) ? "启动 " : "停止 ") + device.name;
                    entry.result = "FAILED";
                    entry.resultName = Labels.result("FAILED");
                    entry.detail = "设备当前状态：" + device.statusName + "，指令未下发";
                    entry.elapsedMs = 200 + (long) (Math.random() * 500);
                    store.appendLog(entry);
                    created.add(entry);
                    continue;
                }

                if ("START".equals(action)) {
                    device.running = true;
                    device.level = targetLevel;
                    device.current = "PUMP".equals(device.type) ? 1.42 : 1.18;
                    entry.command = "人工启动 " + device.name + "（" + Labels.fanLevel(targetLevel) + "）";
                } else {
                    device.running = false;
                    device.level = 0;
                    device.current = 0;
                    entry.command = "人工停止 " + device.name;
                }
                entry.result = "SUCCESS";
                entry.resultName = Labels.result("SUCCESS");
                entry.detail = "手动控制指令下发成功，设备状态已更新";
                entry.elapsedMs = 200 + (long) (Math.random() * 600);
                store.appendLog(entry);
                created.add(entry);
                lockedHouses.add(device.houseId);
            }

            for (String houseId : lockedHouses) {
                HouseEnv env = store.env.get(houseId);
                if (env == null) {
                    continue;
                }
                env.locked = true;
                env.lockedBy = operatorName;
                env.lockedAt = now;
                env.lockReason = reasonText;
                env.mode = "MANUAL";

                ExecutionLog lockLog = new ExecutionLog(store.nextLogId(), store.nextTraceId(), now,
                        houseId, env.houseName);
                lockLog.action = "LOCK";
                lockLog.actionName = Labels.logAction("LOCK");
                lockLog.trigger = reasonText;
                lockLog.command = "锁定 " + env.houseName + " 自动规则";
                lockLog.devices = List.of();
                lockLog.deviceNames = List.of();
                lockLog.result = "SUCCESS";
                lockLog.resultName = Labels.result("SUCCESS");
                lockLog.detail = "人工接管期间自动调控规则暂停";
                lockLog.source = "MANUAL";
                lockLog.sourceName = Labels.source("MANUAL");
                lockLog.elapsedMs = 150;

                VideoEvent video = videoService.createEvent(houseId, "MANUAL", "人工接管", lockLog.id, now);
                lockLog.videoUrl = video.clipUrl;
                store.appendLog(lockLog);
                created.add(lockLog);
            }

            List<ExecutionLog> newestFirst = new ArrayList<>(created);
            newestFirst.sort((a, b) -> {
                if (a.time == null || b.time == null) {
                    return 0;
                }
                return b.time.compareTo(a.time);
            });

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("message", "已下发 " + created.size() + " 条控制与锁定记录，"
                    + lockedHouses.size() + " 个猪舍进入人工接管");
            result.put("logs", newestFirst);
            result.put("lockedHouses", new ArrayList<>(lockedHouses));
            return result;
        }
    }

    public Map<String, Object> unlock(String houseId, String operator) {
        synchronized (store.lock) {
            if (houseId == null || houseId.isBlank()) {
                throw ApiException.badRequest("houseId 不能为空");
            }
            HouseEnv env = store.env.get(houseId);
            if (env == null) {
                throw ApiException.notFound("猪舍不存在：" + houseId);
            }
            String operatorName = operator == null || operator.isBlank() ? "admin" : operator;
            env.locked = false;
            env.lockedBy = null;
            env.lockedAt = null;
            env.lockReason = null;
            env.mode = "AUTO";

            LocalDateTime now = LocalDateTime.now();
            ExecutionLog entry = new ExecutionLog(store.nextLogId(), store.nextTraceId(), now,
                    houseId, env.houseName);
            entry.action = "UNLOCK";
            entry.actionName = Labels.logAction("UNLOCK");
            entry.trigger = "人工解除锁定";
            entry.command = "解除 " + env.houseName + " 自动规则锁定";
            entry.devices = List.of();
            entry.deviceNames = List.of();
            entry.result = "SUCCESS";
            entry.resultName = Labels.result("SUCCESS");
            entry.detail = "操作人 " + operatorName + " 已解除人工锁定，自动规则恢复评估";
            entry.source = "MANUAL";
            entry.sourceName = Labels.source("MANUAL");
            entry.elapsedMs = 120;
            store.appendLog(entry);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("message", "已解除 " + env.houseName + " 人工锁定，自动调控恢复");
            return result;
        }
    }
}
