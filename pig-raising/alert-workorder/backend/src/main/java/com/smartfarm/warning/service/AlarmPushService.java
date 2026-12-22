package com.smartfarm.warning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartfarm.warning.common.AlarmLevelUtil;
import com.smartfarm.warning.common.BusinessException;
import com.smartfarm.warning.entity.AlarmPushLog;
import com.smartfarm.warning.entity.AlarmRecord;
import com.smartfarm.warning.entity.PushChannel;
import com.smartfarm.warning.mapper.AlarmPushLogMapper;
import com.smartfarm.warning.mapper.PushChannelMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 多渠道告警推送模块：站内消息 / 短信 / 邮件 / 企业微信机器人
 */
@Service
@RequiredArgsConstructor
public class AlarmPushService {

    private final PushChannelMapper channelMapper;
    private final AlarmPushLogMapper pushLogMapper;

    /**
     * 按已启用的通道推送告警，并记录推送日志
     */
    public List<AlarmPushLog> push(AlarmRecord alarm) {
        // 分级推送：仅选择已启用且最低触发等级不高于当前告警等级的通道
        List<PushChannel> channels = channelMapper.selectList(
                new LambdaQueryWrapper<PushChannel>()
                        .eq(PushChannel::getEnabled, 1)
                        .and(w -> w.isNull(PushChannel::getMinLevel)
                                .or().le(PushChannel::getMinLevel, alarm.getAlarmLevel()))
                        .orderByAsc(PushChannel::getId));
        List<AlarmPushLog> logs = new ArrayList<>();
        for (PushChannel channel : channels) {
            AlarmPushLog log = new AlarmPushLog();
            log.setAlarmId(alarm.getId());
            log.setAlarmNo(alarm.getAlarmNo());
            log.setChannel(channel.getChannelCode());
            log.setChannelName(channel.getChannelName());
            log.setReceiver(channel.getReceiver());
            log.setContent(buildContent(alarm));
            // 模拟推送：站内/短信/邮件均视为发送成功
            log.setPushStatus(1);
            log.setPushTime(LocalDateTime.now());
            pushLogMapper.insert(log);
            logs.add(log);
        }
        return logs;
    }

    /**
     * 重新推送（模拟）
     */
    public AlarmPushLog resend(Long id) {
        AlarmPushLog log = pushLogMapper.selectById(id);
        if (log == null) {
            throw new BusinessException("推送记录不存在");
        }
        log.setPushStatus(1);
        log.setPushTime(LocalDateTime.now());
        pushLogMapper.updateById(log);
        return log;
    }

    private String buildContent(AlarmRecord alarm) {
        BigDecimal value = alarm.getActualValue();
        String unit = unitOf(alarm.getMetric());
        return String.format("【智慧养殖环境预警】%s %s实测 %s%s，超出正常范围 %s~%s%s，超限 %s%%，告警等级：%s，告警时间：%s，请及时处置。",
                alarm.getBarnName(),
                alarm.getMetricName(),
                value != null ? value.stripTrailingZeros().toPlainString() : "-",
                unit,
                alarm.getWarnMin() != null ? alarm.getWarnMin().stripTrailingZeros().toPlainString() : "-",
                alarm.getWarnMax() != null ? alarm.getWarnMax().stripTrailingZeros().toPlainString() : "-",
                unit,
                alarm.getDeviationRatio() != null ? alarm.getDeviationRatio().stripTrailingZeros().toPlainString() : "-",
                AlarmLevelUtil.name(alarm.getAlarmLevel()),
                alarm.getAlarmTime());
    }

    private String unitOf(String metric) {
        if (metric == null) {
            return "";
        }
        switch (metric) {
            case "temperature":
            case "water_temp":
                return "℃";
            case "humidity":
                return "%RH";
            case "nh3":
            case "co2":
                return "ppm";
            case "light":
                return "lux";
            default:
                return "";
        }
    }
}
