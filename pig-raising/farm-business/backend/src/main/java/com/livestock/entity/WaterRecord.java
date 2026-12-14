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
@TableName("water_record")
public class WaterRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceNo;
    private Long barnId;
    private Long zoneId;
    private BigDecimal flow;
    private BigDecimal waterTemp;
    private BigDecimal quality;
    private LocalDateTime recordTime;
    private Integer warningFlag;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
