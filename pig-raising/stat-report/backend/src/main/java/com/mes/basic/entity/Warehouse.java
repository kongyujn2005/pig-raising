package com.mes.basic.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Warehouse（表 bd_warehouse）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bd_warehouse")
public class Warehouse extends BaseEntity {

    /** 仓库编码 */
    private String code;

    /** 仓库名称 */
    private String name;

    /** 仓库类型 */
    private String whType;

    /** 库位 */
    private String location;

    /** 备注 */
    private String remark;

}
