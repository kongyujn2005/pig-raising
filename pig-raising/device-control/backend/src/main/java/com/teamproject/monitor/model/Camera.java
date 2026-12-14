package com.teamproject.monitor.model;

/**
 * 摄像头视图（由 CAMERA 类型设备派生）。
 */
public class Camera {

    public String id;
    public String name;
    public String houseId;
    public String houseName;
    public String position;
    public String status;
    public boolean online;
    public String preset;
    public String streamUrl;

    public Camera() {
    }

    public Camera(String id, String name, String houseId, String houseName, String position, String status) {
        this.id = id;
        this.name = name;
        this.houseId = houseId;
        this.houseName = houseName;
        this.position = position;
        this.status = status;
    }
}
