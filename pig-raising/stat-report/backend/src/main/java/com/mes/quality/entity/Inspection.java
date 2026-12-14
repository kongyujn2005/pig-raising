package com.mes.quality.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Inspection（表 qc_inspection）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("qc_inspection")
public class Inspection extends BaseId {

    /** 检验单号 */
    private String inspectNo;

    /** 工单 */
    private Long workOrderId;

    /** 工序任务 */
    private Long taskId;

    /** 物料 */
    private Long materialId;

    /** 生产批次 */
    private String batchNo;

    /** 检验数量 */
    private Integer inspectQty;

    /** 合格数量 */
    private Integer qualifiedQty;

    /** 不良数量 */
    private Integer defectQty;

    /** PASS/FAIL */
    private String result;

    /** 检验员 */
    private String inspector;

    /** 检验时间 */
    private LocalDateTime inspectTime;

    /** 备注 */
    private String remark;

}
