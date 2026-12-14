package com.livestock.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class TransferDTO {

    @NotEmpty(message = "请选择畜禽")
    private List<Long> ids;

    @NotNull(message = "请选择目标分区")
    private Long targetZoneId;

    private String reason;
    private String operator;
}
