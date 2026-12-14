package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("water_threshold")
public class WaterThreshold {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long barnId;
    private BigDecimal flowMin;
    private BigDecimal flowMax;
    private BigDecimal tempMin;
    private BigDecimal tempMax;
    private BigDecimal qualityMin;
    private BigDecimal qualityMax;
    private Integer enabled;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
