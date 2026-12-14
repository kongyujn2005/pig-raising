package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预警处置工单
 */
@Data
@TableName("work_order")
public class WorkOrder {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long alarmId;
    private String alarmNo;
    private String title;
    private String content;
    private Integer level;
    /**
     * 0待分派 1处理中 2待验收 3已关闭
     */
    private Integer status;
    private String creatorName;
    private Long handlerId;
    private String handlerName;
    private LocalDateTime deadline;
    private LocalDateTime assignTime;
    private LocalDateTime finishTime;
    private LocalDateTime closeTime;
    private String handleResult;
    private String acceptRemark;
    private Integer evaluateScore;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
