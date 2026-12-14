package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("livestock")
public class Livestock {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "耳标不能为空")
    private String earTag;

    private String batchNo;
    private String category;
    private String variety;
    private String breed;
    private String gender;
    private LocalDate birthDate;
    private LocalDateTime entryTime;
    private String source;
    private Long zoneId;
    private BigDecimal weight;
    private String status;
    private String remark;

    @TableField(exist = false)
    private Integer ageDays;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
