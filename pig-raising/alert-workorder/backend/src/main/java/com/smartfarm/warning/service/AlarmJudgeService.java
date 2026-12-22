package com.smartfarm.warning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartfarm.warning.common.AlarmLevelUtil;
import com.smartfarm.warning.entity.AlarmRecord;
import com.smartfarm.warning.entity.SensorData;
import com.smartfarm.warning.entity.SensorDevice;
import com.smartfarm.warning.entity.WarnRule;
import com.smartfarm.warning.mapper.AlarmRecordMapper;
import com.smartfarm.warning.mapper.WarnRuleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 异常预警判定模块 + 告警等级划分模块
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmJudgeService {

    private static final DateTimeFormatter NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final WarnRuleMapper ruleMapper;
    private final AlarmRecordMapper alarmMapper;
    private final AlarmPushService pushService;
    private final WorkOrderService workOrderService;

    @Value("${warning.repeat-minutes:30}")
    private long repeatMinutes;

    @Value("${warning.auto-order-level:3}")
    private int autoOrderLevel;

    /**
     * 对一条采集数据进行规则判定，超出阈值则生成告警、推送并视等级自动建单
     */
    public List<AlarmRecord> judge(SensorDevice device, SensorData data, String barnName, String livestockType) {
        LambdaQueryWrapper<WarnRule> wrapper = new LambdaQueryWrapper<WarnRule>()
                .eq(WarnRule::getEnabled, 1)
                .eq(WarnRule::getMetric, data.getMetric())
                .and(w -> w.isNull(WarnRule::getBarnId).or().eq(WarnRule::getBarnId, data.getBarnId()));
        if (livestockType != null && !livestockType.isEmpty()) {
            wrapper.and(w -> w.isNull(WarnRule::getLivestockType)
                    .or().eq(WarnRule::getLivestockType, "")
                    .or().eq(WarnRule::getLivestockType, livestockType));
        }
        List<WarnRule> rules = ruleMapper.selectList(wrapper);
        List<AlarmRecord> created = new ArrayList<>();
        WarnRule rule = pickRule(rules, data.getBarnId(), livestockType);
        if (rule != null) {
            AlarmRecord alarm = judgeOne(rule, device, data, barnName);
            if (alarm != null) {
                created.add(alarm);
            }
        }
        return created;
    }

    /**
     * 规则匹配优先级：圈舍专属规则 > 养殖分类规则 > 全局规则
     */
    private WarnRule pickRule(List<WarnRule> rules, Long barnId, String livestockType) {
        WarnRule livestockRule = null;
        WarnRule globalRule = null;
        for (WarnRule rule : rules) {
            boolean typeEmpty = rule.getLivestockType() == null || rule.getLivestockType().isEmpty();
            boolean typeMatches = typeEmpty
                    || (livestockType != null && rule.getLivestockType().equals(livestockType));
            if (!typeMatches) {
                continue;
            }
            if (rule.getBarnId() != null && rule.getBarnId().equals(barnId)) {
                return rule;
            }
            if (rule.getBarnId() == null) {
                if (!typeEmpty) {
                    if (livestockRule == null) {
                        livestockRule = rule;
                    }
                } else if (globalRule == null) {
                    globalRule = rule;
                }
            }
        }
        return livestockRule != null ? livestockRule : globalRule;
    }

    private AlarmRecord judgeOne(WarnRule rule, SensorDevice device, SensorData data, String barnName) {
        BigDecimal value = data.getValue();
        boolean exceedHigh = value.compareTo(rule.getWarnMax()) > 0;
        boolean exceedLow = value.compareTo(rule.getWarnMin()) < 0;
        if (!exceedHigh && !exceedLow) {
            return null;
        }
        BigDecimal bound = exceedHigh ? rule.getWarnMax() : rule.getWarnMin();
        BigDecimal base = bound.abs().compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ONE : bound.abs();
        BigDecimal ratio = value.subtract(bound).abs()
                .divide(base, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
        int level = grade(ratio, rule);

        // 重复告警抑制：同一规则、同一圈舍在抑制期内只保留一条未关闭告警
        LocalDateTime suppressFrom = LocalDateTime.now().minusMinutes(repeatMinutes);
        Long repeat = alarmMapper.selectCount(new LambdaQueryWrapper<AlarmRecord>()
                .eq(AlarmRecord::getRuleId, rule.getId())
                .eq(AlarmRecord::getBarnId, data.getBarnId())
                .in(AlarmRecord::getStatus, 0, 1)
                .ge(AlarmRecord::getAlarmTime, suppressFrom));
        if (repeat != null && repeat > 0) {
            log.info("告警重复，已抑制：{} {}", rule.getRuleName(), value);
            return null;
        }

        String content = String.format("%s %s%s %s正常%s %s%s（超限 %s%%）",
                data.getMetricName(),
                value.stripTrailingZeros().toPlainString(),
                data.getUnit() == null ? "" : data.getUnit(),
                exceedHigh ? "高于" : "低于",
                exceedHigh ? "上限" : "下限",
                bound.stripTrailingZeros().toPlainString(),
                data.getUnit() == null ? "" : data.getUnit(),
                ratio.stripTrailingZeros().toPlainString());

        AlarmRecord alarm = new AlarmRecord();
        alarm.setAlarmNo("AL" + LocalDateTime.now().format(NO_FORMATTER)
                + ThreadLocalRandom.current().nextInt(10, 100));
        alarm.setRuleId(rule.getId());
        alarm.setBarnId(data.getBarnId());
        alarm.setBarnName(barnName == null ? "" : barnName);
        alarm.setDeviceCode(data.getDeviceCode());
        alarm.setMetric(data.getMetric());
        alarm.setMetricName(data.getMetricName());
        alarm.setActualValue(value);
        alarm.setWarnMin(rule.getWarnMin());
        alarm.setWarnMax(rule.getWarnMax());
        alarm.setDeviationRatio(ratio);
        alarm.setAlarmLevel(level);
        alarm.setAlarmContent(content);
        alarm.setStatus(0);
        alarm.setAlarmTime(LocalDateTime.now());
        alarmMapper.insert(alarm);

        try {
            pushService.push(alarm);
        } catch (Exception e) {
            log.error("告警推送失败", e);
        }

        if (level >= autoOrderLevel) {
            try {
                workOrderService.createFromAlarm(alarm, "系统自动");
                log.info("等级{}告警自动创建工单：{}", level, alarm.getAlarmNo());
            } catch (Exception e) {
                log.error("自动创建工单失败", e);
            }
        }
        return alarm;
    }

    /**
     * 告警等级划分：按超限百分比落入规则配置的等级区间
     */
    private int grade(BigDecimal ratio, WarnRule rule) {
        if (ratio.compareTo(rule.getGradeMinorRatio()) <= 0) {
            return 1;
        }
        if (ratio.compareTo(rule.getGradeMajorRatio()) <= 0) {
            return 2;
        }
        if (ratio.compareTo(rule.getGradeCriticalRatio()) <= 0) {
            return 3;
        }
        return 4;
    }
}
