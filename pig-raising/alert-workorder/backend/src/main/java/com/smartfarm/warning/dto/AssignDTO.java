package com.smartfarm.warning.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 工单分派参数
 */
@Data
public class AssignDTO {

    @NotNull(message = "请选择处置人员")
    private Long handlerId;

    private String remark;

    private String operator;
}
