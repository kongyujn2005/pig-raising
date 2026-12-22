package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 预警告警记录
 */
@Data
@TableName("alarm_record")
public class AlarmRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String alarmNo;
    private Long ruleId;
    private Long barnId;
    private String barnName;
    private String deviceCode;
    private String metric;
    private String metricName;
    private BigDecimal actualValue;
    private BigDecimal warnMin;
    private BigDecimal warnMax;
    private BigDecimal deviationRatio;
    private Integer alarmLevel;
    private String alarmContent;
    private Integer status;
    private String ignoreReason;
    private String ignoreOperator;
    private LocalDateTime alarmTime;
    private LocalDateTime closeTime;
    private LocalDateTime createTime;
}
