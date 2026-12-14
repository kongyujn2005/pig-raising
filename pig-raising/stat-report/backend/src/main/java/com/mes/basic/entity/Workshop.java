package com.mes.basic.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Workshop（表 bd_workshop）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bd_workshop")
public class Workshop extends BaseEntity {

    /** 车间编码 */
    private String code;

    /** 车间名称 */
    private String name;

    /** 负责人 */
    private String manager;

    /** 1 启用 0 停用 */
    private Integer status;

    /** 备注 */
    private String remark;

}
