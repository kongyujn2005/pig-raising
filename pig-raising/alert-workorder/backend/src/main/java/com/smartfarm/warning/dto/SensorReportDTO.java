package com.smartfarm.warning.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 传感器数据上报参数
 */
@Data
public class SensorReportDTO {

    @NotBlank(message = "设备编号不能为空")
    private String deviceCode;

    @NotNull(message = "采集数值不能为空")
    private BigDecimal value;

    /**
     * 采集时间，为空时取当前时间
     */
    private LocalDateTime collectTime;
}
