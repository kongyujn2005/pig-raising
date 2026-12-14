package com.livestock.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
public class IotReportDTO {

    @NotBlank(message = "设备编号不能为空")
    private String deviceNo;

    private Long barnId;
    private Long zoneId;
    private LocalDateTime recordTime;

    /** 指标编码 -> 指标值，例如 {"air_temp": 25.5, "nh3": 12} */
    private Map<String, BigDecimal> metrics;
}
