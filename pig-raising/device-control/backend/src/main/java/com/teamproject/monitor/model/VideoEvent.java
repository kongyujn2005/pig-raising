package com.teamproject.monitor.model;

import java.time.LocalDateTime;

/**
 * 视频联动事件。
 */
public class VideoEvent {

    public String id;
    public LocalDateTime time;
    public String houseId;
    public String houseName;
    public String cameraId;
    public String cameraName;
    public String eventType;
    public String eventName;
    public String preset;
    public boolean recording;
    public String clipUrl;
    public String tag;
    public int durationSeconds;
    public String relatedLogId;

    public VideoEvent() {
    }

    public VideoEvent(String id, LocalDateTime time, String houseId, String houseName) {
        this.id = id;
        this.time = time;
        this.houseId = houseId;
        this.houseName = houseName;
    }
}
