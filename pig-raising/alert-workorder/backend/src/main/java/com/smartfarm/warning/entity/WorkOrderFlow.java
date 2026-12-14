package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单流转记录
 */
@Data
@TableName("work_order_flow")
public class WorkOrderFlow {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String action;
    private Integer fromStatus;
    private Integer toStatus;
    private String operator;
    private String remark;
    private LocalDateTime createTime;
}
