package com.teamproject.monitor.model;

/**
 * 环境遥测点。
 */
public class TelemetryPoint {

    public String time;
    public double temperature;
    public double humidity;

    public TelemetryPoint() {
    }

    public TelemetryPoint(String time, double temperature, double humidity) {
        this.time = time;
        this.temperature = temperature;
        this.humidity = humidity;
    }
}
