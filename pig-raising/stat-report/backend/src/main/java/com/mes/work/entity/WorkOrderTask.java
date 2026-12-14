package com.mes.work.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * WorkOrderTask（表 wo_task）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wo_task")
public class WorkOrderTask extends BaseId {

    /** 所属工单 */
    private Long workOrderId;

    /** 工序顺序 */
    private Integer seqNo;

    /** 工序 */
    private Long processId;

    /** 设备 */
    private Long deviceId;

    /** 计划数量 */
    private Integer planQty;

    /** 完成数量 */
    private Integer doneQty;

    /** 操作工 */
    private String operator;

    /** PENDING/RUNNING/DONE */
    private String status;

    /** 计划开始 */
    private LocalDateTime planStart;

    /** 计划结束 */
    private LocalDateTime planEnd;

    /** 备注 */
    private String remark;

}
