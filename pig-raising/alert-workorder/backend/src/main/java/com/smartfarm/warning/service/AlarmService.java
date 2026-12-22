package com.smartfarm.warning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartfarm.warning.common.BusinessException;
import com.smartfarm.warning.common.PageResult;
import com.smartfarm.warning.entity.AlarmPushLog;
import com.smartfarm.warning.entity.AlarmRecord;
import com.smartfarm.warning.dto.IgnoreDTO;
import com.smartfarm.warning.entity.WorkOrder;
import com.smartfarm.warning.mapper.AlarmPushLogMapper;
import com.smartfarm.warning.mapper.AlarmRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 告警日志记录模块：查询、忽略、转工单
 */
@Service
@RequiredArgsConstructor
public class AlarmService {

    private final AlarmRecordMapper alarmMapper;
    private final AlarmPushLogMapper pushLogMapper;
    private final WorkOrderService workOrderService;

    public PageResult<AlarmRecord> page(long page, long size, Integer level, Integer status,
                                        Long barnId, String keyword,
                                        LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<AlarmRecord> wrapper = new LambdaQueryWrapper<AlarmRecord>()
                .eq(level != null, AlarmRecord::getAlarmLevel, level)
                .eq(status != null, AlarmRecord::getStatus, status)
                .eq(barnId != null, AlarmRecord::getBarnId, barnId)
                .ge(startTime != null, AlarmRecord::getAlarmTime, startTime)
                .le(endTime != null, AlarmRecord::getAlarmTime, endTime)
                .and(keyword != null && !keyword.isEmpty(), w -> w
                        .like(AlarmRecord::getAlarmNo, keyword)
                        .or().like(AlarmRecord::getBarnName, keyword)
                        .or().like(AlarmRecord::getMetricName, keyword))
                .orderByDesc(AlarmRecord::getAlarmTime);
        Page<AlarmRecord> p = alarmMapper.selectPage(new Page<>(page, size), wrapper);
        return new PageResult<>(p.getTotal(), p.getRecords());
    }

    public Map<String, Object> detail(Long id) {
        AlarmRecord alarm = alarmMapper.selectById(id);
        if (alarm == null) {
            throw new BusinessException("告警记录不存在");
        }
        List<AlarmPushLog> logs = pushLogMapper.selectList(new LambdaQueryWrapper<AlarmPushLog>()
                .eq(AlarmPushLog::getAlarmId, id)
                .orderByAsc(AlarmPushLog::getId));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("alarm", alarm);
        result.put("pushLogs", logs);
        return result;
    }

    @Transactional
    public AlarmRecord ignore(Long id, IgnoreDTO dto) {
        AlarmRecord alarm = alarmMapper.selectById(id);
        if (alarm == null) {
            throw new BusinessException("告警记录不存在");
        }
        if (alarm.getStatus() != null && alarm.getStatus() != 0) {
            throw new BusinessException("仅待处理告警可以忽略");
        }
        if (dto == null || dto.getRemark() == null || dto.getRemark().trim().isEmpty()) {
            throw new BusinessException("请填写忽略原因");
        }
        alarm.setStatus(3);
        alarm.setIgnoreReason(dto.getRemark().trim());
        alarm.setIgnoreOperator(dto.getOperator() == null || dto.getOperator().trim().isEmpty()
                ? "尹俊皓" : dto.getOperator().trim());
        alarm.setCloseTime(LocalDateTime.now());
        alarmMapper.updateById(alarm);
        return alarm;
    }

    @Transactional
    public WorkOrder createOrder(Long id, String operator) {
        AlarmRecord alarm = alarmMapper.selectById(id);
        if (alarm == null) {
            throw new BusinessException("告警记录不存在");
        }
        if (alarm.getStatus() != null && alarm.getStatus() == 3) {
            throw new BusinessException("告警已忽略，无法创建工单");
        }
        return workOrderService.createFromAlarm(alarm,
                operator == null || operator.isEmpty() ? "尹俊皓" : operator);
    }
}
