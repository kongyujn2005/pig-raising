package com.mes.work.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * WorkReport（表 wo_report）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wo_report")
public class WorkReport extends BaseId {

    /** 工序任务 */
    private Long taskId;

    /** 工单 */
    private Long workOrderId;

    /** 报工数量 */
    private Integer reportQty;

    /** 良品数 */
    private Integer goodQty;

    /** 不良数 */
    private Integer badQty;

    /** 报工人 */
    private String operator;

    /** 报工时间 */
    private LocalDateTime reportTime;

    /** 备注 */
    private String remark;

}
