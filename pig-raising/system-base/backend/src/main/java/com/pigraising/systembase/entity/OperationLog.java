package com.pigraising.systembase.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志：记录人员对平台的关键操作，供审计查询
 */
@Data
@TableName("operation_log")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 操作人 */
    private String operator;

    /** 所属模块，如 人员权限管理 */
    private String module;

    /** 操作类型：新增/修改/删除/查询/登录/备份/导出/停用 */
    private String actionType;

    /** 来源 IP */
    private String ip;

    /** 接口耗时（毫秒） */
    private Integer costMs;

    /** 执行结果：成功 / 失败 */
    private String result;

    /** 详细内容 */
    private String detail;

    /** 操作时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
