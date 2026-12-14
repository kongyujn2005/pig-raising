package com.pigraising.envmonitor.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 实时指标卡片数据
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RealtimeMetric {

    /** 指标英文键，如 temperature */
    private String key;

    /** 指标中文名，如 舍内温度 */
    private String label;

    /** 当前值，无数据时为 null */
    private Double value;

    /** 单位 */
    private String unit;

    /** 正常范围下限 */
    private Double min;

    /** 正常范围上限 */
    private Double max;

    /** 与上一条数据的比较结果：上升 / 下降 / 平稳 */
    private String trend;
}
