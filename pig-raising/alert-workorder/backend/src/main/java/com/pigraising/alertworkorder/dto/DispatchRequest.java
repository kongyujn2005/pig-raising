package com.pigraising.alertworkorder.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * 工单分派请求体
 */
@Data
public class DispatchRequest {

    @NotBlank(message = "处置人不能为空")
    private String assignee;

    @NotNull(message = "要求完成时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;
}
