package com.pigraising.alertworkorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单流转记录：创建、分派、处理、闭环各节点留存
 */
@Data
@TableName("work_order_flow")
public class WorkOrderFlow {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属工单 id */
    private Long orderId;

    /** 流转节点：创建 / 分派 / 处理中 / 闭环 */
    private String node;

    /** 操作人 */
    private String operator;

    /** 节点说明 */
    private String remark;

    /** 节点发生时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
