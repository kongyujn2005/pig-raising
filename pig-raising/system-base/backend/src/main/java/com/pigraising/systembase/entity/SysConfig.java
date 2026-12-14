package com.pigraising.systembase.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统基础配置：键值对形式，valueType 决定前端用什么控件渲染
 */
@Data
@TableName("sys_config")
public class SysConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 配置键，唯一，如 platform_name */
    private String configKey;

    /** 配置名称，如 平台名称 */
    private String configName;

    /** 配置值，统一按字符串存储，开关类为 true / false */
    private String configValue;

    /** 值类型：文本 / 数字 / 开关 / 枚举 */
    private String valueType;

    /** 配置说明 */
    private String description;

    /** 是否允许在页面修改：1 可改 0 只读 */
    private Integer editable;

    /** 最近修改人 */
    private String updatedBy;

    /** 最近修改时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
