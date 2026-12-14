package com.pigraising.alertworkorder.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;

/**
 * 工单创建请求体
 */
@Data
public class WorkOrderCreateRequest {

    @NotBlank(message = "栏舍不能为空")
    private String barn;

    @NotBlank(message = "问题描述不能为空")
    private String description;

    /** 优先级：低 / 中 / 高，不传记为「中」 */
    private String priority;

    /** 来源告警，如 氨气超限告警 */
    private String sourceAlarm;

    /** 处置人，不传则创建后处于待分派 */
    private String assignee;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;
}
