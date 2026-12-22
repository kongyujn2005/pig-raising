package com.smartfarm.warning.dto;

import lombok.Data;

/**
 * 推送通道配置参数
 */
@Data
public class ChannelUpdateDTO {

    private Integer enabled;

    private String receiver;

    /** 最低触发告警等级：1一般 2较重 3严重 4紧急 */
    private Integer minLevel;
}
