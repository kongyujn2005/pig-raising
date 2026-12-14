package com.pigraising.envmonitor.dto;

import lombok.Data;

/**
 * 采集任务启停请求体
 */
@Data
public class StatusRequest {

    /** 目标状态：运行中 / 已暂停；不传则在两种状态间切换 */
    private String status;
}
