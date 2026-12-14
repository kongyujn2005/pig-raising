package com.mes.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Customer（表 od_customer）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("od_customer")
public class Customer extends BaseEntity {

    /** 客户编码 */
    private String code;

    /** 客户名称 */
    private String name;

    /** 联系人 */
    private String contact;

    /** 联系电话 */
    private String phone;

    /** 地址 */
    private String address;

    /** 备注 */
    private String remark;

}
