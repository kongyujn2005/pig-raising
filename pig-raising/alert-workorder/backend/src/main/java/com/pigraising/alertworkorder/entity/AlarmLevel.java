package com.pigraising.alertworkorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 告警等级：颜色标识、响应时限与升级条件
 */
@Data
@TableName("alarm_level")
public class AlarmLevel {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 等级名称：提示 / 一般 / 严重 / 紧急 */
    private String name;

    /** 前端展示颜色，如 #E6A23C */
    private String color;

    /** 要求响应时限（分钟） */
    private Integer responseMinutes;

    /** 升级条件说明 */
    private String escalateCondition;

    /** 排序号，越小越靠前 */
    private Integer sortNo;
}
