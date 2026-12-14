package com.pigraising.envmonitor.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 阈值更新请求体
 */
@Data
public class ThresholdUpdateRequest {

    @NotNull(message = "下限不能为空")
    private Double min;

    @NotNull(message = "上限不能为空")
    private Double max;

    /** 单位，不传则保持原值 */
    private String unit;

    /** 告警等级：一般 / 严重，不传则保持原值 */
    private String level;

    /** 修改人，不传记为 system */
    private String updatedBy;
}
