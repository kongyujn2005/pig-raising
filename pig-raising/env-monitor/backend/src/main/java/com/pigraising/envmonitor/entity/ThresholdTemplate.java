package com.pigraising.envmonitor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阈值模板：一组阈值配置的复用单元
 */
@Data
@TableName("threshold_template")
public class ThresholdTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 模板名称 */
    private String name;

    /** 适用栏舍类型：育肥舍 / 保育舍 / 母猪舍 */
    private String scope;

    /** 包含指标项数 */
    private Integer metrics;

    /** 已套用栏舍数量 */
    private Integer usedBy;

    /** 说明 */
    private String remark;

    /** 最近更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
