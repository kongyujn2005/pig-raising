package com.mes.stock.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * StockTxn（表 st_txn）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("st_txn")
public class StockTxn extends BaseId {

    /** 流水号 */
    private String txnNo;

    /** 物料 */
    private Long materialId;

    /** 仓库 */
    private Long warehouseId;

    /** 批次号 */
    private String batchNo;

    /** IN/OUT */
    private String txnType;

    /** 数量 */
    private Integer qty;

    /** 关联单号（工单号等） */
    private String refNo;

    /** 操作人 */
    private String operator;

    /** 发生时间 */
    private LocalDateTime txnTime;

    /** 备注 */
    private String remark;

}
