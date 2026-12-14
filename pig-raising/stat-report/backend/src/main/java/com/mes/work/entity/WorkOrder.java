package com.mes.work.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * WorkOrder（表 wo_work_order）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wo_work_order")
public class WorkOrder extends BaseEntity {

    /** 工单号 */
    private String orderNo;

    /** 来源销售订单 */
    private Long salesOrderId;

    /** 产品 */
    private Long materialId;

    /** 生产车间 */
    private Long workshopId;

    /** 计划数量 */
    private Integer planQty;

    /** 报工数量 */
    private Integer doneQty;

    /** 良品数 */
    private Integer goodQty;

    /** 不良数 */
    private Integer badQty;

    /** DRAFT/RELEASED/RUNNING/COMPLETED/CLOSED */
    private String status;

    /** 优先级 1 高 2 中 3 低 */
    private Integer priority;

    /** 计划开工 */
    private LocalDateTime planStart;

    /** 计划完工 */
    private LocalDateTime planEnd;

    /** 备注 */
    private String remark;

}
