package com.mes.basic.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseEntity;
import java.math.BigDecimal;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Material（表 bd_material）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bd_material")
public class Material extends BaseEntity {

    /** 物料编码 */
    private String code;

    /** 物料名称 */
    private String name;

    /** 规格 */
    private String spec;

    /** 单位 */
    private String unit;

    /** 物料类型 */
    private String matType;

    /** 安全库存 */
    private Integer safetyStock;

    /** 单价 */
    private BigDecimal price;

    /** 备注 */
    private String remark;

}
