package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 环境预警规则
 */
@Data
@TableName("warn_rule")
public class WarnRule {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String ruleName;
    private Long barnId;
    /** 适用养殖分类，NULL 表示全部分类 */
    private String livestockType;
    private String metric;
    private String metricName;
    private String unit;
    private BigDecimal warnMin;
    private BigDecimal warnMax;
    private BigDecimal gradeMinorRatio;
    private BigDecimal gradeMajorRatio;
    private BigDecimal gradeCriticalRatio;
    private Integer enabled;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
