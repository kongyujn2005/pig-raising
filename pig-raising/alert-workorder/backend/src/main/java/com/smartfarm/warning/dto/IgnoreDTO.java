package com.smartfarm.warning.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 告警忽略参数
 */
@Data
public class IgnoreDTO {

    private String remark;

    private String operator;
}
