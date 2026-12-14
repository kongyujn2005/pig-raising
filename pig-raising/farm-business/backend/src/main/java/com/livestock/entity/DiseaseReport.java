package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("disease_report")
public class DiseaseReport {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String reportNo;
    private Long livestockId;
    private String earTag;
    private String batchNo;
    private Long zoneId;
    private String symptoms;
    private LocalDateTime reportTime;
    private String description;
    private String photos;
    private String suggestion;
    private String status;
    private String reporter;
    private String handleRemark;
    private LocalDateTime handleTime;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
