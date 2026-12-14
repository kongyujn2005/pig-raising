package com.pigraising.systembase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pigraising.systembase.dto.PageResult;
import com.pigraising.systembase.entity.OperationLog;
import com.pigraising.systembase.mapper.OperationLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 操作日志查询与补录
 */
@Service
@RequiredArgsConstructor
public class OperationLogService {

    public static final String OPERATOR_SYSTEM = "系统";
    public static final String RESULT_SUCCESS = "成功";

    /** 分页时单页最大条数 */
    private static final long MAX_PAGE_SIZE = 200;

    private final OperationLogMapper operationLogMapper;

    /**
     * 日志分页：按操作人、操作类型与时间范围筛选，时间格式 yyyy-MM-dd HH:mm:ss
     */
    public PageResult<OperationLog> page(String operator, String actionType,
                                         LocalDateTime beginTime, LocalDateTime endTime,
                                         long pageNum, long pageSize) {
        long current = pageNum < 1 ? 1 : pageNum;
        long size = pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);

        LambdaQueryWrapper<OperationLog> wrapper = Wrappers.<OperationLog>lambdaQuery()
                .like(StringUtils.hasText(operator), OperationLog::getOperator, operator)
                .eq(StringUtils.hasText(actionType), OperationLog::getActionType, actionType)
                .ge(beginTime != null, OperationLog::getCreatedAt, beginTime)
                .le(endTime != null, OperationLog::getCreatedAt, endTime)
                .orderByDesc(OperationLog::getCreatedAt)
                .orderByDesc(OperationLog::getId);

        Page<OperationLog> page = operationLogMapper.selectPage(new Page<>(current, size), wrapper);
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    public OperationLog findById(Long id) {
        return operationLogMapper.selectById(id);
    }

    /**
     * 补录一条操作日志：未传操作人 / 结果 / 时间时补默认值
     */
    public OperationLog create(OperationLog log) {
        if (!StringUtils.hasText(log.getOperator())) {
            log.setOperator(OPERATOR_SYSTEM);
        }
        if (!StringUtils.hasText(log.getResult())) {
            log.setResult(RESULT_SUCCESS);
        }
        if (log.getCreatedAt() == null) {
            log.setCreatedAt(LocalDateTime.now());
        }
        if (log.getCostMs() == null) {
            log.setCostMs(0);
        }
        operationLogMapper.insert(log);
        return log;
    }

    public boolean delete(Long id) {
        return operationLogMapper.deleteById(id) > 0;
    }
}
