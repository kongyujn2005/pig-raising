package com.pigraising.envmonitor.controller;

import com.pigraising.envmonitor.common.Result;
import com.pigraising.envmonitor.entity.CleanRule;
import com.pigraising.envmonitor.service.CleanRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数据清洗规则
 */
@RestController
@RequestMapping("/clean/rules")
@RequiredArgsConstructor
public class CleanRuleController {

    private final CleanRuleService cleanRuleService;

    @GetMapping
    public Result<List<CleanRule>> list() {
        return Result.success(cleanRuleService.listRules());
    }
}
