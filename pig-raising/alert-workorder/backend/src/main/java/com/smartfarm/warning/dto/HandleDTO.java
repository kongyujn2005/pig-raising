package com.smartfarm.warning.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 工单处置完成参数
 */
@Data
public class HandleDTO {

    @NotBlank(message = "请填写处置结果")
    private String result;

    private String operator;
}
