package com.mes.stock.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Inventory（表 st_inventory）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("st_inventory")
public class Inventory extends BaseId {

    /** 物料 */
    private Long materialId;

    /** 仓库 */
    private Long warehouseId;

    /** 库存数量 */
    private Integer qty;

    /** 更新时间 */
    private LocalDateTime updateTime;

}
