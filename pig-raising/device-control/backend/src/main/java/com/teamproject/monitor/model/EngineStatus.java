package com.teamproject.monitor.model;

import java.time.LocalDateTime;

/**
 * 模拟引擎状态。
 */
public class EngineStatus {

    public boolean running;
    public long tick;
    public LocalDateTime lastTickAt;
    public int intervalSeconds;

    public EngineStatus() {
    }

    public EngineStatus(boolean running, long tick, LocalDateTime lastTickAt, int intervalSeconds) {
        this.running = running;
        this.tick = tick;
        this.lastTickAt = lastTickAt;
        this.intervalSeconds = intervalSeconds;
    }
}
