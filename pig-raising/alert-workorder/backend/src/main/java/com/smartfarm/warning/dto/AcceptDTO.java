package com.smartfarm.warning.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 工单验收参数
 */
@Data
public class AcceptDTO {

    @NotNull(message = "请选择验收结果")
    private Boolean pass;

    private String remark;

    private Integer score;

    private String operator;
}
