package com.pigraising.alertworkorder.controller;

import com.pigraising.alertworkorder.common.Result;
import com.pigraising.alertworkorder.entity.AlarmRule;
import com.pigraising.alertworkorder.service.AlarmRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 告警规则
 */
@RestController
@RequestMapping("/alarm/rules")
@RequiredArgsConstructor
public class AlarmRuleController {

    private final AlarmRuleService alarmRuleService;

    @GetMapping
    public Result<List<AlarmRule>> list() {
        return Result.success(alarmRuleService.listRules());
    }

    /**
     * 启用 / 停用规则：无需请求体，直接取反当前状态
     */
    @PutMapping("/{id}/toggle")
    public Result<AlarmRule> toggle(@PathVariable Long id) {
        AlarmRule rule = alarmRuleService.toggle(id);
        if (rule == null) {
            return Result.error(404, "告警规则不存在：" + id);
        }
        return Result.success(rule);
    }
}
