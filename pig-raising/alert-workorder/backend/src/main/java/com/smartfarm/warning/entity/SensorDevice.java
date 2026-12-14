package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 环境传感器设备
 */
@Data
@TableName("sensor_device")
public class SensorDevice {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String deviceCode;
    private String deviceName;
    private Long barnId;
    private String metric;
    private String metricName;
    private String unit;
    private Integer status;
    private LocalDateTime createTime;
}
