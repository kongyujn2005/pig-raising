package com.pigraising.alertworkorder.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 工单闭环请求体
 */
@Data
public class CloseRequest {

    @NotBlank(message = "处置说明不能为空")
    private String remark;

    /** 处置结果，如 已恢复正常 / 需持续观察，不传则只记处置说明 */
    private String result;
}
