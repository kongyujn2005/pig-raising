package com.mes.basic.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Device（表 bd_device）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("bd_device")
public class Device extends BaseEntity {

    /** 设备编码 */
    private String code;

    /** 设备名称 */
    private String name;

    /** 所属产线 */
    private Long lineId;

    /** 设备类型 */
    private String devType;

    /** 规格型号 */
    private String model;

    /** RUNNING/IDLE/FAULT/OFFLINE */
    private String status;

    /** 采集网关 IP */
    private String ip;

    /** 投用日期 */
    private LocalDateTime installDate;

    /** 备注 */
    private String remark;

}
