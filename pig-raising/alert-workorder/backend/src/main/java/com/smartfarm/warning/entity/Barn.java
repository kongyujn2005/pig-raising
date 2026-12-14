package com.smartfarm.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 养殖圈舍
 */
@Data
@TableName("barn")
public class Barn {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String barnCode;
    private String barnName;
    private String livestockType;
    private String location;
    private LocalDateTime createTime;
}
