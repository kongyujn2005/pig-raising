package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 告警推送通道配置
 */
@Data
@TableName("push_channel")
public class PushChannel {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String channelCode;
    private String channelName;
    private String receiver;
    private Integer enabled;
    /** 最低触发告警等级：1一般 2较重 3严重 4紧急 */
    private Integer minLevel;
    private String remark;
    private LocalDateTime updateTime;
}
