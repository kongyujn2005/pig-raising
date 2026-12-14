package com.smartfarm.warning.dto;

import lombok.Data;

/**
 * 模拟设备上报参数
 */
@Data
public class SimulateDTO {

    /**
     * 指定设备编号，为空时随机选择在线设备
     */
    private String deviceCode;

    /**
     * 生成条数，默认 5 条
     */
    private Integer count;
}
