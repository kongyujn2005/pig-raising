package com.pigraising.alertworkorder.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 告警判定命中结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlarmJudgeHit {

    /** 命中的规则 id */
    private Long ruleId;

    /** 规则名称 */
    private String ruleName;

    /** 判定指标 */
    private String metric;

    /** 判定条件描述 */
    private String conditionDesc;

    /** 实测值 */
    private Double actualValue;

    /** 触发阈值 */
    private Double thresholdValue;

    /** 持续时长（分钟） */
    private Integer duration;
}
