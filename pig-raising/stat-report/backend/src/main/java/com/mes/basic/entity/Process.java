package com.mes.basic.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseEntity;
import java.math.BigDecimal;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Process（表 bd_process）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bd_process")
public class Process extends BaseEntity {

    /** 工序编码 */
    private String code;

    /** 工序名称 */
    private String name;

    /** 工序类型 */
    private String procType;

    /** 标准工时(h) */
    private BigDecimal stdHours;

    /** 所属车间 */
    private Long workshopId;

    /** 备注 */
    private String remark;

}
