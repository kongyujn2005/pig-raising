package com.pigraising.alertworkorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预警工单：由告警生成，经分派、处理到闭环
 */
@Data
@TableName("work_order")
public class WorkOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 工单号，如 WO20261214001 */
    private String orderNo;

    /** 来源告警（告警日志 / 外部告警编号） */
    private String sourceAlarm;

    /** 栏舍，如 1号栏舍 */
    private String barn;

    /** 问题描述 */
    private String description;

    /** 优先级：低 / 中 / 高 */
    private String priority;

    /** 处置人 */
    private String assignee;

    /** 要求完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;

    /** 状态：待分派 / 处理中 / 已闭环 */
    private String status;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /** 闭环时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime closedAt;
}
