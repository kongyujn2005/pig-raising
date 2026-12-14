package com.pigraising.envmonitor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 清洗规则
 */
@Data
@TableName("clean_rule")
public class CleanRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 规则名称 */
    private String name;

    /** 规则类型：空值过滤 / 范围校验 / 去重 */
    private String type;

    /** 作用字段，多个用逗号分隔 */
    private String field;

    /** 处理动作说明 */
    private String action;

    /** 是否启用 */
    private Boolean enabled;

    /** 累计命中条数 */
    private Integer hit;
}
