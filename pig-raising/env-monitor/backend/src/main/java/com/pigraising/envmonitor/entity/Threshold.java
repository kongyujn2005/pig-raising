package com.pigraising.envmonitor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阈值配置：按栏舍 + 指标维护上下限
 */
@Data
@TableName("threshold")
public class Threshold {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 栏舍，如 1号栏舍 */
    private String barn;

    /** 指标名称：温度 / 湿度 / 氨气 / 二氧化碳 / 光照 */
    private String metric;

    /** 下限，列名 min_value（min 为 MySQL 函数名，避免歧义） */
    @TableField("min_value")
    private Double min;

    /** 上限，列名 max_value */
    @TableField("max_value")
    private Double max;

    /** 单位 */
    private String unit;

    /** 告警等级：一般 / 严重 */
    private String level;

    /** 最近修改人 */
    private String updatedBy;

    /** 最近修改时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
