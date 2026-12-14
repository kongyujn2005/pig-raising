package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("livestock_change")
public class LivestockChange {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long livestockId;
    private String earTag;
    private String changeType;
    private Long fromZoneId;
    private Long toZoneId;
    private LocalDateTime changeTime;
    private String reason;
    private String operator;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
