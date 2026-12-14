package com.pigraising.envmonitor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 传感器台账
 */
@Data
@TableName("sensor")
public class Sensor {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 传感器编号，如 TH-001 */
    private String code;

    /** 传感器名称，如 1号栏舍温湿度传感器 */
    private String name;

    /** 监测类型：温湿度 / 氨气 / 二氧化碳 / 光照 */
    private String type;

    /** 通信协议：Modbus-TCP / MQTT / HTTP */
    private String protocol;

    /** 通信地址 ip:port */
    private String address;

    /** 是否在线 */
    private Boolean online;

    /** 最近上报时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastTime;
}
