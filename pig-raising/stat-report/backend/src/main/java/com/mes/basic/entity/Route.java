package com.mes.basic.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.math.BigDecimal;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Route（表 bd_route）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bd_route")
public class Route extends BaseId {

    /** 物料 */
    private Long materialId;

    /** 工序顺序 */
    private Integer seqNo;

    /** 工序 */
    private Long processId;

    /** 标准工时(h) */
    private BigDecimal stdHours;

    /** 备注 */
    private String remark;

}
