package com.pigraising.alertworkorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 告警规则：指标 + 判定条件 + 持续时长
 */
@Data
@TableName("alarm_rule")
public class AlarmRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 规则名称，如 温度过高预警 */
    private String name;

    /** 判定指标：温度 / 湿度 / 氨气 / 二氧化碳 / 光照 */
    private String metric;

    /** 判定条件描述，如 温度 > 28.0（判定接口按此解析运算符与阈值） */
    private String conditionDesc;

    /** 持续时长（分钟），即条件连续满足多久才生成告警 */
    private Integer duration;

    /** 是否启用 */
    private Boolean enabled;

    /** 累计命中次数 */
    private Integer hitCount;
}
