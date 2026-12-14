package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("water_alert")
public class WaterAlert {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceNo;
    private Long barnId;
    private Long zoneId;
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
