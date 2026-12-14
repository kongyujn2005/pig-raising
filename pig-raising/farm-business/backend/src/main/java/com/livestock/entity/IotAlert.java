package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("iot_alert")
public class IotAlert {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceNo;
    private String category;
    private Long barnId;
    private Long zoneId;
    private String metricCode;
    private String metricName;
    private String alertType;
    private String alertValue;
    private String thresholdDesc;
    private LocalDateTime alertTime;
    private String status;
    private String handleRemark;
    private LocalDateTime handleTime;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
