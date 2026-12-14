package com.mes.quality.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mes.common.BaseId;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Defect（表 qc_defect）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("qc_defect")
public class Defect extends BaseId {

    /** 检验单 */
    private Long inspectionId;

    /** 缺陷类型 */
    private String defectType;

    /** 数量 */
    private Integer qty;

    /** 描述 */
    private String description;

    /** 现场图片 */
    private String imageUrl;

    /** 记录时间 */
    private LocalDateTime createTime;

}
