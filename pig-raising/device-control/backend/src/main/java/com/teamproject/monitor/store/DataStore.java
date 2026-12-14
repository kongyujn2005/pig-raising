package com.teamproject.monitor.store;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Component;

import com.teamproject.monitor.model.Alarm;
import com.teamproject.monitor.model.Device;
import com.teamproject.monitor.model.ExecutionLog;
import com.teamproject.monitor.model.HouseEnv;
import com.teamproject.monitor.model.Rule;
import com.teamproject.monitor.model.TelemetryPoint;
import com.teamproject.monitor.model.VideoEvent;

/**
 * 内存数据仓。所有写操作由调用方持有 {@link #lock} 以保证一致性。
 */
@Component
public class DataStore {

    public static final int TELEMETRY_LIMIT = 90;
    public static final int LOG_LIMIT = 200;
    public static final int VIDEO_LIMIT = 100;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    public final Object lock = new Object();

    public final Map<String, String> houses = new LinkedHashMap<>();
    public final Map<String, HouseEnv> env = new ConcurrentHashMap<>();
    public final Map<String, Deque<TelemetryPoint>> telemetry = new ConcurrentHashMap<>();
    public final Map<String, Device> devices = new ConcurrentHashMap<>();
    public final Map<String, Rule> rules = new ConcurrentHashMap<>();
    public final Map<String, Alarm> alarms = new ConcurrentHashMap<>();
    public final Deque<ExecutionLog> logs = new ConcurrentLinkedDeque<>();
    public final Deque<VideoEvent> videoEvents = new ConcurrentLinkedDeque<>();

    private final AtomicLong logSeq = new AtomicLong();
    private final AtomicLong traceSeq = new AtomicLong();
    private final AtomicLong alarmSeq = new AtomicLong();
    private final AtomicLong videoSeq = new AtomicLong();
    private final AtomicLong workOrderSeq = new AtomicLong();

    private volatile boolean seedDone;

    public boolean isSeedDone() {
        return seedDone;
    }

    public void markSeedDone() {
        this.seedDone = true;
    }

    public String nextLogId() {
        return "LOG-" + LocalDate.now().format(DAY) + "-" + String.format("%04d", logSeq.incrementAndGet());
    }

    public String nextTraceId() {
        return "TRC-" + LocalDate.now().format(DAY) + "-" + String.format("%04d", traceSeq.incrementAndGet());
    }

    public String nextAlarmId() {
        return "ALM-" + LocalDate.now().format(DAY) + "-" + String.format("%04d", alarmSeq.incrementAndGet());
    }

    public String nextVideoId() {
        return "VID-" + LocalDate.now().format(DAY) + "-" + String.format("%04d", videoSeq.incrementAndGet());
    }

    public String nextWorkOrderId() {
        return "WO-" + LocalDate.now().format(DAY) + "-" + String.format("%03d", workOrderSeq.incrementAndGet());
    }

    public void appendLog(ExecutionLog log) {
        logs.addFirst(log);
        while (logs.size() > LOG_LIMIT) {
            logs.removeLast();
        }
    }

    public void appendVideoEvent(VideoEvent event) {
        videoEvents.addFirst(event);
        while (videoEvents.size() > VIDEO_LIMIT) {
            videoEvents.removeLast();
        }
    }

    public void appendTelemetry(String houseId, TelemetryPoint point) {
        Deque<TelemetryPoint> deque = telemetry.computeIfAbsent(houseId, key -> new ConcurrentLinkedDeque<>());
        synchronized (deque) {
            deque.addLast(point);
            while (deque.size() > TELEMETRY_LIMIT) {
                deque.pollFirst();
            }
        }
    }

    public List<TelemetryPoint> telemetryOf(String houseId, int limit) {
        Deque<TelemetryPoint> deque = telemetry.get(houseId);
        if (deque == null) {
            return new ArrayList<>();
        }
        synchronized (deque) {
            List<TelemetryPoint> all = new ArrayList<>(deque);
            int from = Math.max(0, all.size() - limit);
            return new ArrayList<>(all.subList(from, all.size()));
        }
    }
}
