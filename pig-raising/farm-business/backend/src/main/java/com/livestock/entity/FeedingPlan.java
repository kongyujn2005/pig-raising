package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("feeding_plan")
public class FeedingPlan {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String planNo;
    private Long zoneId;
    private String batchNo;
    private String feedName;
    private BigDecimal feedAmount;
    private LocalDateTime feedTime;
    private String status;
    private String remark;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
