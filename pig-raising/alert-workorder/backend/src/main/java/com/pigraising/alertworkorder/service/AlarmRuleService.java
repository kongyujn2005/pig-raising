package com.pigraising.alertworkorder.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.alertworkorder.entity.AlarmRule;
import com.pigraising.alertworkorder.mapper.AlarmRuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 告警规则查询与启停
 */
@Service
@RequiredArgsConstructor
public class AlarmRuleService {

    private final AlarmRuleMapper alarmRuleMapper;

    public List<AlarmRule> listRules() {
        return alarmRuleMapper.selectList(Wrappers.<AlarmRule>lambdaQuery().orderByAsc(AlarmRule::getId));
    }

    /**
     * 切换规则启用状态
     *
     * @return 更新后的规则，规则不存在返回 null
     */
    public AlarmRule toggle(Long id) {
        AlarmRule rule = alarmRuleMapper.selectById(id);
        if (rule == null) {
            return null;
        }
        rule.setEnabled(!Boolean.TRUE.equals(rule.getEnabled()));
        alarmRuleMapper.updateById(rule);
        return rule;
    }
}
