package com.teamproject.monitor.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.teamproject.monitor.model.Alarm;
import com.teamproject.monitor.model.Device;
import com.teamproject.monitor.store.DataStore;
import com.teamproject.monitor.support.ApiException;
import com.teamproject.monitor.support.Labels;

/**
 * 告警台账服务。
 */
@Service
public class AlarmService {

    private final DataStore store;

    public AlarmService(DataStore store) {
        this.store = store;
    }

    public List<Alarm> list(String status, String level) {
        List<Alarm> result = new ArrayList<>(store.alarms.values());
        if (status != null && !status.isBlank()) {
            result.removeIf(a -> !status.equalsIgnoreCase(a.status));
        }
        if (level != null && !level.isBlank()) {
            result.removeIf(a -> !level.equalsIgnoreCase(a.level));
        }
        result.sort((a, b) -> {
            if (a.time == null && b.time == null) {
                return 0;
            }
            if (a.time == null) {
                return 1;
            }
            if (b.time == null) {
                return -1;
            }
            return b.time.compareTo(a.time);
        });
        return result;
    }

    public Alarm ack(String id) {
        synchronized (store.lock) {
            Alarm alarm = getOrThrow(id);
            alarm.status = "ACK";
            alarm.statusName = Labels.alarmStatus("ACK");
            return alarm;
        }
    }

    public Alarm resolve(String id) {
        synchronized (store.lock) {
            Alarm alarm = getOrThrow(id);
            alarm.status = "RESOLVED";
            alarm.statusName = Labels.alarmStatus("RESOLVED");
            alarm.resolvedAt = LocalDateTime.now();
            return alarm;
        }
    }

    public Alarm workOrder(String id) {
        synchronized (store.lock) {
            Alarm alarm = getOrThrow(id);
            if (alarm.workOrder == null || alarm.workOrder.isBlank()) {
                alarm.workOrder = store.nextWorkOrderId();
            }
            return alarm;
        }
    }

    public Alarm create(String houseId, Device device, String level, String type, String message,
                        List<String> channels) {
        LocalDateTime now = LocalDateTime.now();
        Alarm alarm = new Alarm(store.nextAlarmId(), now, houseId, store.houses.getOrDefault(houseId, houseId));
        alarm.deviceId = device == null ? null : device.id;
        alarm.deviceName = device == null ? null : device.name;
        alarm.level = level;
        alarm.levelName = Labels.alarmLevel(level);
        alarm.type = type;
        alarm.typeName = Labels.alarmType(type);
        alarm.message = message;
        alarm.status = "OPEN";
        alarm.statusName = Labels.alarmStatus("OPEN");
        alarm.notifiedChannels = channels == null ? List.of() : new ArrayList<>(channels);
        store.alarms.put(alarm.id, alarm);
        return alarm;
    }

    public void resolveByDevice(String deviceId) {
        LocalDateTime now = LocalDateTime.now();
        for (Alarm alarm : store.alarms.values()) {
            if (deviceId.equals(alarm.deviceId)
                    && ("OPEN".equals(alarm.status) || "ACK".equals(alarm.status))) {
                alarm.status = "RESOLVED";
                alarm.statusName = Labels.alarmStatus("RESOLVED");
                alarm.resolvedAt = now;
            }
        }
    }

    public long activeCount() {
        return store.alarms.values().stream()
                .filter(a -> "OPEN".equals(a.status) || "ACK".equals(a.status))
                .count();
    }

    public long activeCountOfHouse(String houseId) {
        return store.alarms.values().stream()
                .filter(a -> houseId.equals(a.houseId))
                .filter(a -> "OPEN".equals(a.status) || "ACK".equals(a.status))
                .count();
    }

    private Alarm getOrThrow(String id) {
        Alarm alarm = store.alarms.get(id);
        if (alarm == null) {
            throw ApiException.notFound("告警不存在：" + id);
        }
        return alarm;
    }
}
