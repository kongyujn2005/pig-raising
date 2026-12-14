package com.pigraising.envmonitor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 采集任务
 */
@Data
@TableName("collect_task")
public class CollectTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 任务名称 */
    private String name;

    /** 关联传感器编号 */
    private String sensorCode;

    /** Quartz cron 表达式 */
    private String cron;

    /** 状态：运行中 / 已暂停 */
    private String status;

    /** 最近执行时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastRun;

    /** 累计采集条数，列为 rows_count（rows 在 MySQL 8 中为保留字） */
    @TableField("rows_count")
    private Integer rows;
}
