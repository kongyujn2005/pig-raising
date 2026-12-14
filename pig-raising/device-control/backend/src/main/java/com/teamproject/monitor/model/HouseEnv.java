package com.teamproject.monitor.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.teamproject.monitor.support.FarmCatalog;

/**
 * 监控单元环境状态（畜禽舍 / 水产塘 / 种植棚通用）。
 * temperature / humidity 固定承载该单元的两个主指标，便于趋势与看板复用。
 */
public class HouseEnv {

    public String houseId;
    public String houseName;
    public String category;
    public String categoryName;
    public String species;
    public String speciesName;
    public String metricAName;
    public String metricAUnit;
    public String metricBName;
    public String metricBUnit;
    public double temperature;
    public double humidity;
    public List<SensorReading> sensors = new ArrayList<>();
    public LocalDateTime updatedAt;
    public boolean locked;
    public String lockedBy;
    public LocalDateTime lockedAt;
    public String lockReason;
    public String mode;
    public String status;
    public String statusName;
    public String statusReason;
    public int activeAlarmCount;
    public int warningSensorCount;
    public int deviceCount;
    public int onlineCount;

    public HouseEnv() {
    }

    public HouseEnv(String houseId, String houseName, FarmCatalog.Species species,
                    double primaryValue, double secondaryValue) {
        this.houseId = houseId;
        this.houseName = houseName;
        this.category = species.category;
        this.categoryName = FarmCatalog.categoryName(species.category);
        this.species = species.code;
        this.speciesName = species.name;
        this.metricAName = FarmCatalog.primaryName(species.category);
        this.metricAUnit = FarmCatalog.primaryUnit(species.category);
        this.metricBName = FarmCatalog.secondaryName(species.category);
        this.metricBUnit = FarmCatalog.secondaryUnit(species.category);
        this.temperature = primaryValue;
        this.humidity = secondaryValue;
        for (String code : FarmCatalog.sensorCodesOf(species.category)) {
            double value = FarmCatalog.defaultValue(species, code);
            if (("airTemp".equals(code) || "waterTemp".equals(code) || "soilTemp".equals(code))) {
                value = primaryValue;
            }
            if (("airHumidity".equals(code) || "dissolvedOxygen".equals(code)
                    || "soilMoisture".equals(code))) {
                value = secondaryValue;
            }
            String status = FarmCatalog.sensorStatus(code, value);
            SensorReading reading = new SensorReading(code, FarmCatalog.sensorName(code),
                    value, FarmCatalog.sensorUnit(code), status);
            reading.statusName = FarmCatalog.statusName(status);
            this.sensors.add(reading);
        }
        this.updatedAt = LocalDateTime.now();
        this.locked = false;
        this.mode = "AUTO";
        this.status = "NORMAL";
    }
}
