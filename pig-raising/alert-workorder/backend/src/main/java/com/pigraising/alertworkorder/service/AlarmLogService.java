package com.pigraising.alertworkorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pigraising.alertworkorder.dto.PageResult;
import com.pigraising.alertworkorder.entity.AlarmLog;
import com.pigraising.alertworkorder.mapper.AlarmLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 告警日志分页查询
 */
@Service
@RequiredArgsConstructor
public class AlarmLogService {

    /** 分页时单页最大条数 */
    private static final long MAX_PAGE_SIZE = 200;

    private final AlarmLogMapper alarmLogMapper;

    /**
     * 告警日志分页：可按等级、时间区间过滤
     */
    public PageResult<AlarmLog> page(String level, LocalDateTime beginTime, LocalDateTime endTime,
                                     long pageNum, long pageSize) {
        long current = pageNum < 1 ? 1 : pageNum;
        long size = pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);

        LambdaQueryWrapper<AlarmLog> wrapper = Wrappers.<AlarmLog>lambdaQuery()
                .eq(StringUtils.hasText(level), AlarmLog::getLevel, level)
                .ge(beginTime != null, AlarmLog::getAlarmTime, beginTime)
                .le(endTime != null, AlarmLog::getAlarmTime, endTime)
                .orderByDesc(AlarmLog::getAlarmTime)
                .orderByDesc(AlarmLog::getId);

        Page<AlarmLog> page = alarmLogMapper.selectPage(new Page<>(current, size), wrapper);
        return new PageResult<>(page.getTotal(), page.getRecords());
    }
}
