package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 运维人员
 */
@Data
@TableName("sys_staff")
public class SysStaff {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String staffName;
    private String phone;
    private String email;
    private String role;
    private String dept;
    private Integer status;
    private LocalDateTime createTime;
}
