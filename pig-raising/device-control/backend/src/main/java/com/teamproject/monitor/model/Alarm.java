package com.teamproject.monitor.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 告警记录。
 */
public class Alarm {

    public String id;
    public LocalDateTime time;
    public String houseId;
    public String houseName;
    public String deviceId;
    public String deviceName;
    public String level;
    public String levelName;
    public String type;
    public String typeName;
    public String message;
    public String status;
    public String statusName;
    public String workOrder;
    public List<String> notifiedChannels;
    public LocalDateTime resolvedAt;

    public Alarm() {
    }

    public Alarm(String id, LocalDateTime time, String houseId, String houseName) {
        this.id = id;
        this.time = time;
        this.houseId = houseId;
        this.houseName = houseName;
    }
}
