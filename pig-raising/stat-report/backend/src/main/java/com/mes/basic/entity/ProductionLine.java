package com.mes.basic.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * ProductionLine（表 bd_line）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bd_line")
public class ProductionLine extends BaseEntity {

    /** 产线编码 */
    private String code;

    /** 产线名称 */
    private String name;

    /** 所属车间 */
    private Long workshopId;

    /** 线长 */
    private String leader;

    /** 1 启用 0 停用 */
    private Integer status;

    /** 备注 */
    private String remark;

}
