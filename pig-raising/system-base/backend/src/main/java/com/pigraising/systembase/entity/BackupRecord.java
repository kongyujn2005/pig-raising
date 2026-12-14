package com.pigraising.systembase.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 备份记录：自动 / 手动备份的文件台账
 */
@Data
@TableName("backup_record")
public class BackupRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 备份文件名，如 system_base_20261214_020000.sql */
    private String fileName;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 备份类型：自动 / 手动 */
    private String backupType;

    /** 状态：成功 / 进行中 / 失败 */
    private String status;

    /** 操作人，自动备份为 系统 */
    private String operator;

    /** 备注 */
    private String remark;

    /** 备份创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /** 最近一次被恢复的时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime restoredAt;
}
