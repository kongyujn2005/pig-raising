package com.pigraising.systembase.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 状态切换入参：status 为 1 启用 / 0 停用，缺省时在两者间切换
 */
@Data
public class StatusRequest {

    @NotNull(message = "状态不能为空")
    private Integer status;
}
