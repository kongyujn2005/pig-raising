package com.pigraising.envmonitor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 环境采集数据
 */
@Data
@TableName("env_data")
public class EnvData {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 采集时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime collectTime;

    /** 采集来源传感器编号 */
    private String sensorCode;

    /** 舍内温度（℃） */
    private Double temperature;

    /** 舍内湿度（%） */
    private Double humidity;

    /** 氨气浓度（ppm） */
    private Double ammonia;

    /** 二氧化碳浓度（ppm） */
    private Integer co2;

    /** 光照强度（lx） */
    private Integer light;

    /** 是否已清洗 */
    private Boolean cleaned;
}
