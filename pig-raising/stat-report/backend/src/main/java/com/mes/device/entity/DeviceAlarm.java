package com.mes.device.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * DeviceAlarm（表 dev_alarm）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dev_alarm")
public class DeviceAlarm extends BaseId {

    /** 设备 */
    private Long deviceId;

    /** 报警代码 */
    private String alarmCode;

    /** HIGH/MEDIUM/LOW */
    private String alarmLevel;

    /** 报警内容 */
    private String message;

    /** 报警时间 */
    private LocalDateTime alarmTime;

    /** 0 未处理 1 已处理 */
    private Integer handled;

    /** 处理时间 */
    private LocalDateTime handleTime;

    /** 处理人 */
    private String handler;

    /** 备注 */
    private String remark;

}
