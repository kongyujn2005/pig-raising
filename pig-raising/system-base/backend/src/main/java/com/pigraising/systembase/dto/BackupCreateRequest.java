package com.pigraising.systembase.dto;

import lombok.Data;

/**
 * 手动备份入参：均为可选，缺省时按手动备份处理
 */
@Data
public class BackupCreateRequest {

    /** 备份类型：自动 / 手动 */
    private String backupType;

    /** 操作人 */
    private String operator;

    /** 备注 */
    private String remark;
}
