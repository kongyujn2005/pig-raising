package com.teamproject.monitor.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.teamproject.monitor.model.Device;
import com.teamproject.monitor.model.ExecutionLog;
import com.teamproject.monitor.model.HouseEnv;
import com.teamproject.monitor.store.DataStore;
import com.teamproject.monitor.support.ApiException;
import com.teamproject.monitor.support.FarmCatalog;
import com.teamproject.monitor.support.Labels;

/**
 * 设备台账服务。
 */
@Service
public class DeviceService {

    private final DataStore store;
    private final AutoControlService autoControlService;
    private final AlarmService alarmService;
    private final VideoService videoService;

    public DeviceService(DataStore store, AutoControlService autoControlService,
                         AlarmService alarmService, VideoService videoService) {
        this.store = store;
        this.autoControlService = autoControlService;
        this.alarmService = alarmService;
        this.videoService = videoService;
    }

    public List<Device> list(String houseId, String type, String status, String keyword,
                             String category, String species) {
        List<Device> result = new ArrayList<>();
        for (Device device : store.devices.values()) {
            if (houseId != null && !houseId.isBlank() && !houseId.equals(device.houseId)) {
                continue;
            }
            if (category != null && !category.isBlank() && !category.equalsIgnoreCase(device.category)) {
                continue;
            }
            if (species != null && !species.isBlank() && !species.equalsIgnoreCase(device.species)) {
                continue;
            }
            if (type != null && !type.isBlank() && !type.equalsIgnoreCase(device.type)) {
                continue;
            }
            if (status != null && !status.isBlank() && !status.equalsIgnoreCase(device.status)) {
                continue;
            }
            if (keyword != null && !keyword.isBlank()) {
                String key = keyword.toLowerCase();
                boolean matched = (device.name != null && device.name.toLowerCase().contains(key))
                        || (device.id != null && device.id.toLowerCase().contains(key));
                if (!matched) {
                    continue;
                }
            }
            result.add(device);
        }
        result.sort(Comparator
                .comparing((Device device) -> device.type == null ? "" : device.type)
                .thenComparing(device -> device.id == null ? "" : device.id));
        return result;
    }

    public Map<String, Object> meta() {
        List<Map<String, String>> houses = new ArrayList<>();
        store.houses.forEach((id, name) -> {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("id", id);
            item.put("name", name);
            HouseEnv env = store.env.get(id);
            if (env != null) {
                item.put("category", env.category);
                item.put("categoryName", env.categoryName);
                item.put("species", env.species);
                item.put("speciesName", env.speciesName);
            }
            houses.add(item);
        });
        List<Map<String, String>> types = new ArrayList<>();
        for (String type : List.of("FAN", "PUMP", "AERATOR", "VALVE", "SENSOR", "CAMERA", "OTHER")) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("value", type);
            item.put("label", Labels.deviceType(type));
            types.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("houses", houses);
        result.put("types", types);
        result.put("categories", FarmCatalog.categoryOptions());
        result.put("sensorTypes", FarmCatalog.sensorOptions());
        return result;
    }

    public Device get(String id) {
        Device device = store.devices.get(id);
        if (device == null) {
            throw ApiException.notFound("设备不存在：" + id);
        }
        return device;
    }

    public Device create(Device input) {
        synchronized (store.lock) {
            if (input == null || input.name == null || input.name.isBlank()) {
                throw ApiException.badRequest("设备名称不能为空");
            }
            if (input.houseId == null || input.houseId.isBlank()) {
                throw ApiException.badRequest("所属猪舍不能为空");
            }
            String houseName = store.houses.get(input.houseId);
            if (houseName == null) {
                throw ApiException.badRequest("猪舍不存在：" + input.houseId);
            }
            String type = (input.type == null || input.type.isBlank()) ? "OTHER" : input.type.toUpperCase();
            String id = input.id;
            if (id == null || id.isBlank()) {
                id = nextDeviceId(type);
            } else if (store.devices.containsKey(id)) {
                throw ApiException.badRequest("设备编号已存在：" + id);
            }

            Device device = new Device(id, input.name, type, input.houseId);
            device.typeName = Labels.deviceType(type);
            device.houseName = houseName;
            applyScope(device, input.houseId);
            device.sensorCode = input.sensorCode;
            device.sensorName = sensorName(input.sensorCode);
            device.sensorUnit = sensorUnit(input.sensorCode);
            device.location = input.location == null || input.location.isBlank() ? houseName : input.location;
            device.protocol = input.protocol == null || input.protocol.isBlank() ? "Modbus TCP" : input.protocol;
            device.ratedPower = input.ratedPower == null || input.ratedPower.isBlank() ? "--" : input.ratedPower;
            device.status = input.status == null || input.status.isBlank() ? "ONLINE" : input.status;
            device.statusName = Labels.deviceStatus(device.status);
            device.running = input.running && "ONLINE".equals(device.status);
            device.level = Math.max(0, Math.min(2, input.level));
            device.current = device.running ? Math.max(0, input.current) : 0;
            device.health = input.health <= 0 ? 100 : Math.min(100, input.health);
            device.backupId = input.backupId == null || input.backupId.isBlank() ? null : input.backupId;
            device.isBackup = input.isBackup;
            device.remark = input.remark;
            device.backupName = backupName(device.backupId);
            store.devices.put(id, device);
            return device;
        }
    }

    public Device update(String id, Device input) {
        synchronized (store.lock) {
            Device device = get(id);
            if (input.name != null && !input.name.isBlank()) {
                device.name = input.name;
            }
            if (input.type != null && !input.type.isBlank()) {
                device.type = input.type.toUpperCase();
                device.typeName = Labels.deviceType(device.type);
            }
            if (input.houseId != null && !input.houseId.isBlank()) {
                String houseName = store.houses.get(input.houseId);
                if (houseName == null) {
                    throw ApiException.badRequest("猪舍不存在：" + input.houseId);
                }
                device.houseId = input.houseId;
                device.houseName = houseName;
                applyScope(device, input.houseId);
            }
            if (input.sensorCode != null) {
                device.sensorCode = input.sensorCode;
                device.sensorName = sensorName(input.sensorCode);
                device.sensorUnit = sensorUnit(input.sensorCode);
            }
            if (input.location != null) {
                device.location = input.location;
            }
            if (input.protocol != null) {
                device.protocol = input.protocol;
            }
            if (input.ratedPower != null) {
                device.ratedPower = input.ratedPower;
            }
            if (input.status != null && !input.status.isBlank()) {
                device.status = input.status;
                device.statusName = Labels.deviceStatus(device.status);
            }
            if (!"ONLINE".equals(device.status)) {
                device.running = false;
                device.level = 0;
                device.current = 0;
            } else {
                device.running = input.running;
                device.level = Math.max(0, Math.min(2, input.level));
                device.current = Math.max(0, input.current);
            }
            if (input.health > 0) {
                device.health = Math.min(100, input.health);
            }
            if (input.backupId != null) {
                device.backupId = input.backupId.isBlank() ? null : input.backupId;
                device.backupName = backupName(device.backupId);
            }
            device.isBackup = input.isBackup;
            if (input.remark != null) {
                device.remark = input.remark;
            }
            return device;
        }
    }

    public void delete(String id) {
        synchronized (store.lock) {
            if (store.devices.remove(id) == null) {
                throw ApiException.notFound("设备不存在：" + id);
            }
        }
    }

    public Device fault(String id, String reason) {
        synchronized (store.lock) {
            Device device = get(id);
            device.status = "FAULT";
            device.statusName = Labels.deviceStatus("FAULT");
            device.running = false;
            device.level = 0;
            device.current = 0;

            String message = device.name + "发生故障"
                    + (reason == null || reason.isBlank() ? "" : "：" + reason);
            alarmService.create(device.houseId, device, "CRITICAL", "DEVICE_FAULT", message,
                    List.of("短信", "站内信", "语音电话"));

            LocalDateTime now = LocalDateTime.now();
            videoService.createEvent(device.houseId, "FAULT", "故障取证", null, now);

            autoControlService.handleDeviceFault(id);
            return device;
        }
    }

    public Device recover(String id) {
        synchronized (store.lock) {
            Device device = get(id);
            device.status = "ONLINE";
            device.statusName = Labels.deviceStatus("ONLINE");
            device.health = 96;
            device.running = false;
            device.level = 0;
            device.current = 0;
            alarmService.resolveByDevice(id);

            LocalDateTime now = LocalDateTime.now();
            ExecutionLog logEntry = new ExecutionLog(store.nextLogId(), store.nextTraceId(), now,
                    device.houseId, device.houseName);
            logEntry.action = "RECOVER";
            logEntry.actionName = Labels.logAction("RECOVER");
            logEntry.trigger = "人工确认设备恢复";
            logEntry.command = "设备恢复上线";
            logEntry.devices = List.of(device.id);
            logEntry.deviceNames = List.of(device.name);
            logEntry.result = "SUCCESS";
            logEntry.resultName = Labels.result("SUCCESS");
            logEntry.detail = "设备已恢复在线，健康度 96";
            logEntry.source = "SYSTEM";
            logEntry.sourceName = Labels.source("SYSTEM");
            logEntry.failover = false;
            logEntry.elapsedMs = 300;
            store.appendLog(logEntry);
            return device;
        }
    }

    private String nextDeviceId(String type) {
        String prefix = "DEV-" + idPrefix(type) + "-";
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
            case "SENSOR" -> "SEN";
            case "CAMERA" -> "CAM";
            default -> type;
        };
    }

    private void applyScope(Device device, String houseId) {
        HouseEnv env = store.env.get(houseId);
        if (env == null) {
            return;
        }
        device.category = env.category;
        device.categoryName = env.categoryName;
        device.species = env.species;
        device.speciesName = env.speciesName;
    }

    private String sensorName(String sensorCode) {
        if (sensorCode == null || sensorCode.isBlank()) {
            return null;
        }
        if ("MULTI".equals(sensorCode)) {
            return "多参数环境传感器";
        }
        return FarmCatalog.sensorName(sensorCode);
    }

    private String sensorUnit(String sensorCode) {
        if (sensorCode == null || sensorCode.isBlank()) {
            return null;
        }
        if ("MULTI".equals(sensorCode)) {
            return "多参数";
        }
        return FarmCatalog.sensorUnit(sensorCode);
    }

    private String backupName(String backupId) {
        if (backupId == null) {
            return null;
        }
        Device backup = store.devices.get(backupId);
        return backup == null ? null : backup.name;
    }
}
