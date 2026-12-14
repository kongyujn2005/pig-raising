package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("iot_record")
public class IotRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceNo;
    private String category;
    private Long barnId;
    private Long zoneId;
    private String metricCode;
    private String metricName;
    private BigDecimal metricValue;
    private String unit;
    private LocalDateTime recordTime;
    private Integer warningFlag;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
