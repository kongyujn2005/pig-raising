package com.livestock.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WaterReportDTO {

    @NotBlank(message = "设备编号不能为空")
    private String deviceNo;

    @NotNull(message = "栏舍不能为空")
    private Long barnId;

    private Long zoneId;
    private BigDecimal flow;
    private BigDecimal waterTemp;
    private BigDecimal quality;
    private LocalDateTime recordTime;
}
