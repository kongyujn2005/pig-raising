package com.smartfarm.warning.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.smartfarm.warning.common.BusinessException;
import com.smartfarm.warning.common.PageResult;
import com.smartfarm.warning.common.Result;
import com.smartfarm.warning.entity.Barn;
import com.smartfarm.warning.entity.WarnRule;
import com.smartfarm.warning.mapper.BarnMapper;
import com.smartfarm.warning.mapper.WarnRuleMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 预警规则配置（阈值 + 告警等级划分阈值）
 */
@RestController
@RequestMapping("/rules")
@RequiredArgsConstructor
public class RuleController {

    private final WarnRuleMapper ruleMapper;
    private final BarnMapper barnMapper;

    @GetMapping
    public Result<PageResult<WarnRule>> page(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) Integer enabled,
                                             @RequestParam(required = false) String livestockType) {
        Page<WarnRule> p = ruleMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<WarnRule>()
                        .eq(enabled != null, WarnRule::getEnabled, enabled)
                        .eq(livestockType != null && !livestockType.isEmpty(),
                                WarnRule::getLivestockType, livestockType)
                        .and(keyword != null && !keyword.isEmpty(), w -> w
                                .like(WarnRule::getRuleName, keyword)
                                .or().like(WarnRule::getMetricName, keyword))
                        .orderByAsc(WarnRule::getId));
        return Result.success(new PageResult<>(p.getTotal(), p.getRecords()));
    }

    @GetMapping("/list")
    public Result<List<WarnRule>> list() {
        return Result.success(ruleMapper.selectList(new LambdaQueryWrapper<WarnRule>()
                .eq(WarnRule::getEnabled, 1)
                .orderByAsc(WarnRule::getId)));
    }

    @PostMapping
    public Result<WarnRule> create(@RequestBody WarnRule rule) {
        check(rule);
        rule.setId(null);
        rule.setEnabled(rule.getEnabled() == null ? 1 : rule.getEnabled());
        ruleMapper.insert(rule);
        return Result.success(rule);
    }

    @PutMapping("/{id}")
    public Result<WarnRule> update(@PathVariable Long id, @RequestBody WarnRule rule) {
        WarnRule exists = ruleMapper.selectById(id);
        if (exists == null) {
            throw new BusinessException("规则不存在");
        }
        check(rule);
        rule.setId(id);
        rule.setCreateTime(exists.getCreateTime());
        ruleMapper.updateById(rule);
        // updateById 默认忽略 null 字段，这里显式处理“全部圈舍/全部分类”的清空
        if (rule.getBarnId() == null || rule.getLivestockType() == null) {
            LambdaUpdateWrapper<WarnRule> uw = new LambdaUpdateWrapper<WarnRule>()
                    .eq(WarnRule::getId, id);
            if (rule.getBarnId() == null) {
                uw.set(WarnRule::getBarnId, null);
            }
            if (rule.getLivestockType() == null) {
                uw.set(WarnRule::getLivestockType, null);
            }
            ruleMapper.update(null, uw);
        }
        return Result.success(ruleMapper.selectById(id));
    }

    @PutMapping("/{id}/toggle")
    public Result<WarnRule> toggle(@PathVariable Long id, @RequestParam Integer enabled) {
        WarnRule rule = ruleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException("规则不存在");
        }
        rule.setEnabled(enabled);
        ruleMapper.updateById(rule);
        return Result.success(rule);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        ruleMapper.deleteById(id);
        return Result.success();
    }

    private void check(WarnRule rule) {
        if (rule.getRuleName() == null || rule.getRuleName().isEmpty()) {
            throw new BusinessException("规则名称不能为空");
        }
        if (rule.getMetric() == null || rule.getMetric().isEmpty()) {
            throw new BusinessException("监测指标不能为空");
        }
        if (rule.getLivestockType() != null) {
            rule.setLivestockType(rule.getLivestockType().trim());
            if (rule.getLivestockType().isEmpty()) {
                rule.setLivestockType(null);
            }
        }
        if (rule.getBarnId() != null) {
            Barn barn = barnMapper.selectById(rule.getBarnId());
            if (barn == null) {
                throw new BusinessException("适用圈舍不存在");
            }
            if (rule.getLivestockType() != null && !rule.getLivestockType().equals(barn.getLivestockType())) {
                throw new BusinessException("所选圈舍不属于该养殖分类");
            }
        }
        BigDecimal min = rule.getWarnMin();
        BigDecimal max = rule.getWarnMax();
        if (min == null || max == null) {
            throw new BusinessException("阈值上下限不能为空");
        }
        if (min.compareTo(max) >= 0) {
            throw new BusinessException("正常下限必须小于正常上限");
        }
        rule.setGradeMinorRatio(rule.getGradeMinorRatio() == null
                ? BigDecimal.TEN : rule.getGradeMinorRatio());
        rule.setGradeMajorRatio(rule.getGradeMajorRatio() == null
                ? BigDecimal.valueOf(25) : rule.getGradeMajorRatio());
        rule.setGradeCriticalRatio(rule.getGradeCriticalRatio() == null
                ? BigDecimal.valueOf(50) : rule.getGradeCriticalRatio());
        if (!(rule.getGradeMinorRatio().compareTo(rule.getGradeMajorRatio()) < 0
                && rule.getGradeMajorRatio().compareTo(rule.getGradeCriticalRatio()) < 0)) {
            throw new BusinessException("等级阈值需满足：一般 < 较重 < 严重");
        }
    }
}
