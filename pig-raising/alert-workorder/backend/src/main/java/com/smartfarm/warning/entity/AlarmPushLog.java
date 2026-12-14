package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 告警推送日志
 */
@Data
@TableName("alarm_push_log")
public class AlarmPushLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long alarmId;
    private String alarmNo;
    private String channel;
    private String channelName;
    private String receiver;
    private String content;
    private Integer pushStatus;
    private LocalDateTime pushTime;
    private LocalDateTime createTime;
}
