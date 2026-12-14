package com.mes.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SalesOrder（表 od_sales_order）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("od_sales_order")
public class SalesOrder extends BaseEntity {

    /** 订单号 */
    private String orderNo;

    /** 客户 */
    private Long customerId;

    /** 产品 */
    private Long materialId;

    /** 数量 */
    private Integer qty;

    /** 交期 */
    private LocalDateTime deliveryDate;

    /** NEW/PRODUCING/DONE */
    private String status;

    /** 备注 */
    private String remark;

}
