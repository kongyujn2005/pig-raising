package com.mes.stock.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * MaterialBatch（表 st_batch）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("st_batch")
public class MaterialBatch extends BaseId {

    /** 批次号 */
    private String batchNo;

    /** 物料 */
    private Long materialId;

    /** 供应商 */
    private String supplier;

    /** 入库数量 */
    private Integer inQty;

    /** 剩余数量 */
    private Integer remainQty;

    /** 入库时间 */
    private LocalDateTime inDate;

    /** NORMAL/FROZEN */
    private String status;

    /** 备注 */
    private String remark;

}
