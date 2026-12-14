package com.pigraising.envmonitor.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.envmonitor.entity.CleanRule;
import com.pigraising.envmonitor.mapper.CleanRuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 清洗规则查询
 */
@Service
@RequiredArgsConstructor
public class CleanRuleService {

    private final CleanRuleMapper cleanRuleMapper;

    public List<CleanRule> listRules() {
        return cleanRuleMapper.selectList(Wrappers.<CleanRule>lambdaQuery().orderByAsc(CleanRule::getId));
    }
}
