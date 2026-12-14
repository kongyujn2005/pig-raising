package com.teamproject.monitor.model;

/**
 * 设备台账实体。
 */
public class Device {

    public String id;
    public String name;
    public String type;
    public String typeName;
    public String houseId;
    public String houseName;
    public String category;
    public String categoryName;
    public String species;
    public String speciesName;
    public String sensorCode;
    public String sensorName;
    public String sensorUnit;
    public String location;
    public String protocol;
    public String ratedPower;
    public String status;
    public String statusName;
    public boolean running;
    public int level;
    public double current;
    public int health;
    public String backupId;
    public String backupName;
    public boolean isBackup;
    public String remark;

    public Device() {
    }

    public Device(String id, String name, String type, String houseId) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.houseId = houseId;
    }
}
