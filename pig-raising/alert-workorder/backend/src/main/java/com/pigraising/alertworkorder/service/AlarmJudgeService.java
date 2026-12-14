package com.pigraising.alertworkorder.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.alertworkorder.dto.AlarmJudgeHit;
import com.pigraising.alertworkorder.entity.AlarmRule;
import com.pigraising.alertworkorder.mapper.AlarmRuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 异常预警判定：逐条比对启用规则与当前实测值，返回命中的规则
 */
@Service
@RequiredArgsConstructor
public class AlarmJudgeService {

    /** 从 condition_desc 中解析运算符与阈值，如「温度 > 28.0」 */
    private static final Pattern CONDITION_PATTERN =
            Pattern.compile("(>=|<=|>|<|≥|≤)\\s*(-?\\d+(?:\\.\\d+)?)");

    /**
     * 当前实测值（演示用固定样本）：本子系统不负责数据采集，接入
     * 「环境感知与数据采集」子系统的实时上报后，改为取该子系统的最新值即可
     */
    private static final Map<String, Double> SAMPLE_VALUES = new LinkedHashMap<>();

    static {
        SAMPLE_VALUES.put("温度", 30.60);
        SAMPLE_VALUES.put("湿度", 83.20);
        SAMPLE_VALUES.put("氨气", 26.40);
        SAMPLE_VALUES.put("二氧化碳", 1680.0);
        SAMPLE_VALUES.put("光照", 720.0);
    }

    private final AlarmRuleMapper alarmRuleMapper;

    /**
     * 执行一次判定
     *
     * @return 命中的规则列表（条件解析失败或缺少实测值的规则跳过）
     */
    public List<AlarmJudgeHit> judge() {
        List<AlarmRule> rules = alarmRuleMapper.selectList(Wrappers.<AlarmRule>lambdaQuery()
                .eq(AlarmRule::getEnabled, true)
                .orderByAsc(AlarmRule::getId));

        List<AlarmJudgeHit> hits = new ArrayList<>();
        for (AlarmRule rule : rules) {
            Double actualValue = SAMPLE_VALUES.get(rule.getMetric());
            if (actualValue == null) {
                continue;
            }
            Matcher matcher = CONDITION_PATTERN.matcher(
                    rule.getConditionDesc() == null ? "" : rule.getConditionDesc());
            if (!matcher.find()) {
                continue;
            }
            double thresholdValue = Double.parseDouble(matcher.group(2));
            if (matches(actualValue, matcher.group(1), thresholdValue)) {
                hits.add(new AlarmJudgeHit(rule.getId(), rule.getName(), rule.getMetric(),
                        rule.getConditionDesc(), actualValue, thresholdValue, rule.getDuration()));
            }
        }
        return hits;
    }

    /**
     * 比较实测值与阈值：支持 > >= < <= 及其全角写法 ≥ ≤
     */
    private boolean matches(double actualValue, String operator, double thresholdValue) {
        switch (operator) {
            case ">":
                return actualValue > thresholdValue;
            case ">=":
            case "≥":
                return actualValue >= thresholdValue;
            case "<":
                return actualValue < thresholdValue;
            case "<=":
            case "≤":
                return actualValue <= thresholdValue;
            default:
                return false;
        }
    }
}
