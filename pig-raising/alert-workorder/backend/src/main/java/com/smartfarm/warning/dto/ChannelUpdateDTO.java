package com.smartfarm.warning.dto;

import lombok.Data;

/**
 * 推送通道配置参数
 */
@Data
public class ChannelUpdateDTO {

    private Integer enabled;

    private String receiver;
}
