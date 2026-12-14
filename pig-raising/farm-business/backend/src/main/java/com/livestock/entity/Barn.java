package com.livestock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;

@Data
@TableName("barn")
public class Barn {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "栏舍编号不能为空")
    private String barnNo;

    @NotBlank(message = "栏舍名称不能为空")
    private String name;

    private String address;
    private String manager;
    private String status;
    private String category;
    private String remark;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
