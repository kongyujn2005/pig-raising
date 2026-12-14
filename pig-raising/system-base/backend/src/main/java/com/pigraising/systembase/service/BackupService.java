package com.pigraising.systembase.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.systembase.dto.BackupCreateRequest;
import com.pigraising.systembase.entity.BackupRecord;
import com.pigraising.systembase.mapper.BackupRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 备份记录维护：课程设计只维护台账，不真正执行 mysqldump
 */
@Service
@RequiredArgsConstructor
public class BackupService {

    public static final String TYPE_AUTO = "自动";
    public static final String TYPE_MANUAL = "手动";
    public static final String STATUS_SUCCESS = "成功";
    public static final String OPERATOR_SYSTEM = "系统";

    /** 备份文件名前缀，完整格式 system_base_yyyyMMdd_HHmmss.sql */
    private static final String FILE_PREFIX = "system_base_";

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    /** 演示用备份文件基准大小 128MB，附加 0~19MB 抖动 */
    private static final long BASE_FILE_SIZE = 128L * 1024 * 1024;

    private static final long SIZE_JITTER = 20L * 1024 * 1024;

    private final BackupRecordMapper backupRecordMapper;

    /**
     * 备份记录列表，按创建时间倒序
     */
    public List<BackupRecord> list() {
        return backupRecordMapper.selectList(Wrappers.<BackupRecord>lambdaQuery()
                .orderByDesc(BackupRecord::getCreatedAt)
                .orderByDesc(BackupRecord::getId));
    }

    public BackupRecord findById(Long id) {
        return backupRecordMapper.selectById(id);
    }

    /**
     * 立即备份：生成一条成功状态的备份记录
     */
    public BackupRecord create(BackupCreateRequest request) {
        LocalDateTime now = LocalDateTime.now();
        BackupRecord record = new BackupRecord();
        record.setFileName(FILE_PREFIX + now.format(FILE_TIME) + ".sql");
        record.setFileSize(BASE_FILE_SIZE + ThreadLocalRandom.current().nextLong(SIZE_JITTER));
        record.setBackupType(request != null && StringUtils.hasText(request.getBackupType())
                ? request.getBackupType()
                : TYPE_MANUAL);
        record.setStatus(STATUS_SUCCESS);
        record.setOperator(request != null && StringUtils.hasText(request.getOperator())
                ? request.getOperator()
                : OPERATOR_SYSTEM);
        record.setRemark(request != null && StringUtils.hasText(request.getRemark())
                ? request.getRemark()
                : "控制台手动触发的全量备份");
        record.setCreatedAt(now);
        backupRecordMapper.insert(record);
        return record;
    }

    /**
     * 恢复备份：只刷新最近恢复时间，真实恢复需运维在服务器执行
     *
     * @return 更新后的备份记录，记录不存在返回 null
     */
    public BackupRecord restore(Long id) {
        BackupRecord record = backupRecordMapper.selectById(id);
        if (record == null) {
            return null;
        }
        record.setRestoredAt(LocalDateTime.now());
        backupRecordMapper.updateById(record);
        return record;
    }

    public boolean delete(Long id) {
        return backupRecordMapper.deleteById(id) > 0;
    }
}
