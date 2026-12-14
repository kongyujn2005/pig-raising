package com.pigraising.systembase.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 配置项更新入参
 */
@Data
public class ConfigUpdateRequest {

    @NotNull(message = "配置项 id 不能为空")
    private Long id;

    /** 新的配置值，开关类配置传 "true" / "false" */
    private String configValue;

    /** 修改人，缺省为 system */
    private String updatedBy;
}
