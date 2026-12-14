package com.pigraising.alertworkorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 告警日志：每次判定命中的实际值与阈值留痕
 */
@Data
@TableName("alarm_log")
public class AlarmLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 告警发生时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime alarmTime;

    /** 告警栏舍，如 1号栏舍 */
    private String barn;

    /** 告警指标：温度 / 湿度 / 氨气 / 二氧化碳 / 光照 */
    private String metric;

    /** 实测值 */
    private Double actualValue;

    /** 触发阈值 */
    private Double thresholdValue;

    /** 告警等级：提示 / 一般 / 严重 / 紧急 */
    private String level;

    /** 处置状态：未处理 / 已转工单 / 已忽略 */
    private String status;
}
