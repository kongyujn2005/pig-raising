package com.teamproject.monitor.model;

/**
 * 单个传感器实时读数。
 */
public class SensorReading {

    public String code;
    public String name;
    public double value;
    public String unit;
    public String status;
    public String statusName;

    public SensorReading() {
    }

    public SensorReading(String code, String name, double value, String unit, String status) {
        this.code = code;
        this.name = name;
        this.value = value;
        this.unit = unit;
        this.status = status;
    }
}
