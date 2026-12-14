package com.teamproject.monitor.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 联动执行日志。
 */
public class ExecutionLog {

    public String id;
    public String traceId;
    public LocalDateTime time;
    public String houseId;
    public String houseName;
    public String ruleId;
    public String ruleName;
    public String action;
    public String actionName;
    public String trigger;
    public String command;
    public List<String> devices;
    public List<String> deviceNames;
    public String result;
    public String resultName;
    public String detail;
    public String source;
    public String sourceName;
    public boolean failover;
    public long elapsedMs;
    public String videoUrl;

    public ExecutionLog() {
    }

    public ExecutionLog(String id, String traceId, LocalDateTime time, String houseId, String houseName) {
        this.id = id;
        this.traceId = traceId;
        this.time = time;
        this.houseId = houseId;
        this.houseName = houseName;
    }
}
