package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Data
@TableName("zone")
public class Zone {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotNull(message = "请选择归属栏舍")
    private Long barnId;

    @NotBlank(message = "分区编号不能为空")
    private String zoneNo;

    private String location;
    private Integer capacity;
    private Integer currentStock;
    private String zoneType;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
