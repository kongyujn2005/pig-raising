package com.teamproject.monitor.api;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.teamproject.monitor.model.Rule;
import com.teamproject.monitor.service.RuleService;

@RestController
@RequestMapping("/rules")
public class RuleController {

    private final RuleService ruleService;

    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    public List<Rule> list() {
        return ruleService.list();
    }

    @PostMapping
    public Rule create(@RequestBody Rule rule) {
        return ruleService.create(rule);
    }

    @PutMapping("/{id}")
    public Rule update(@PathVariable String id, @RequestBody Rule rule) {
        return ruleService.update(id, rule);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable String id) {
        ruleService.delete(id);
        return Map.of("success", true, "message", "规则已删除");
    }

    @PostMapping("/{id}/toggle")
    public Rule toggle(@PathVariable String id, @RequestBody(required = false) ToggleRequest request) {
        return ruleService.toggle(id, request == null ? null : request.enabled);
    }

    public static class ToggleRequest {
        public Boolean enabled;
    }
}
