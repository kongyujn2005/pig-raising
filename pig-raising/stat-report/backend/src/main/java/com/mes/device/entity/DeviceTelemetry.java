package com.mes.device.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * DeviceTelemetry（表 dev_telemetry）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dev_telemetry")
public class DeviceTelemetry extends BaseId {

    /** 设备 */
    private Long deviceId;

    /** 温度(℃) */
    private BigDecimal temperature;

    /** 转速(rpm) */
    private BigDecimal speed;

    /** 采集产量 */
    private Integer outputCount;

    /** 运行时长(s) */
    private Integer runSeconds;

    /** 设备状态 */
    private String status;

    /** 采集时间 */
    private LocalDateTime collectTime;

}
