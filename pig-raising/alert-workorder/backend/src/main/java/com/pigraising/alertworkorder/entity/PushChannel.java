package com.pigraising.alertworkorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 推送渠道：站内信 / 短信 / 语音 / 企业微信等
 */
@Data
@TableName("push_channel")
public class PushChannel {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 渠道名称，如 短信通知 */
    private String name;

    /** 渠道类型：站内 / 短信 / 语音 / 企业微信 */
    private String channelType;

    /** 是否启用 */
    private Boolean enabled;

    /** 推送目标：手机号 / 群名 / 接收人 */
    private String target;

    /** 最近一次推送时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastPushTime;
}
