package com.teamproject.monitor.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import org.springframework.stereotype.Service;

import com.teamproject.monitor.model.Camera;
import com.teamproject.monitor.model.Device;
import com.teamproject.monitor.model.VideoEvent;
import com.teamproject.monitor.store.DataStore;
import com.teamproject.monitor.support.Labels;

/**
 * 视频监控联动服务。
 */
@Service
public class VideoService {

    private static final DateTimeFormatter CLIP_STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String PRESET = "预置位1-风机区";

    private final DataStore store;
    private final Random random = new Random();

    public VideoService(DataStore store) {
        this.store = store;
    }

    public List<Camera> cameras() {
        List<Device> cameras = new ArrayList<>();
        for (Device device : store.devices.values()) {
            if ("CAMERA".equals(device.type)) {
                cameras.add(device);
            }
        }
        cameras.sort(Comparator.comparing(d -> d.id == null ? "" : d.id));
        List<Camera> result = new ArrayList<>();
        for (Device device : cameras) {
            Camera camera = new Camera(device.id, device.name, device.houseId, device.houseName,
                    device.location, device.status);
            camera.online = "ONLINE".equals(device.status);
            camera.preset = PRESET;
            camera.streamUrl = "/mock/stream/" + device.id;
            result.add(camera);
        }
        return result;
    }

    public List<VideoEvent> events(int limit) {
        List<VideoEvent> result = new ArrayList<>();
        for (VideoEvent event : store.videoEvents) {
            result.add(event);
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    public VideoEvent createEvent(String houseId, String eventType, String tag, String relatedLogId) {
        return createEvent(houseId, eventType, tag, relatedLogId, LocalDateTime.now());
    }

    public VideoEvent createEvent(String houseId, String eventType, String tag, String relatedLogId,
                                  LocalDateTime time) {
        VideoEvent event = new VideoEvent(store.nextVideoId(), time,
                houseId, store.houses.getOrDefault(houseId, houseId));
        Device camera = findCamera(houseId);
        event.cameraId = camera == null ? null : camera.id;
        event.cameraName = camera == null ? null : camera.name;
        event.eventType = eventType;
        event.eventName = Labels.videoEvent(eventType);
        event.preset = PRESET;
        event.recording = true;
        event.clipUrl = clipUrl(houseId, time);
        event.tag = tag;
        event.durationSeconds = 20 + random.nextInt(41);
        event.relatedLogId = relatedLogId;
        store.appendVideoEvent(event);
        return event;
    }

    public String clipUrl(String houseId, LocalDateTime time) {
        return "/mock/video/" + houseId + "/" + time.format(CLIP_STAMP) + ".mp4";
    }

    private Device findCamera(String houseId) {
        return store.devices.values().stream()
                .filter(d -> "CAMERA".equals(d.type) && houseId.equals(d.houseId))
                .sorted(Comparator.comparing(d -> d.id == null ? "" : d.id))
                .findFirst()
                .orElse(null);
    }
}
