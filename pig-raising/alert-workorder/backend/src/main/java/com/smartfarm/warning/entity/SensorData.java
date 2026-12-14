package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 传感器采集数据
 */
@Data
@TableName("sensor_data")
public class SensorData {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String deviceCode;
    private Long barnId;
    private String metric;
    private String metricName;
    private BigDecimal value;
    private String unit;
    private LocalDateTime collectTime;
    private LocalDateTime createTime;
}
