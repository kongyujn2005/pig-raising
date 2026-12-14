package com.pigraising.alertworkorder.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 告警等级更新请求体
 */
@Data
public class AlarmLevelUpdateRequest {

    /** 等级名称：提示 / 一般 / 严重 / 紧急，不传则保持原值 */
    private String name;

    @NotBlank(message = "等级颜色不能为空")
    private String color;

    @NotNull(message = "响应时限不能为空")
    private Integer responseMinutes;

    /** 升级条件说明，不传则保持原值 */
    private String escalateCondition;

    /** 排序号，不传则保持原值 */
    private Integer sortNo;
}
