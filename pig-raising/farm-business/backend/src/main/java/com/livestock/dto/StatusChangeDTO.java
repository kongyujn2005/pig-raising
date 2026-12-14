package com.livestock.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.util.List;

@Data
public class StatusChangeDTO {

    @NotEmpty(message = "请选择畜禽")
    private List<Long> ids;

    private String reason;
    private String operator;
}
