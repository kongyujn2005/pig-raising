package com.livestock.controller;

import com.livestock.common.R;
import com.livestock.service.HealthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {

    private final HealthService healthService;

    @GetMapping("/overview")
    public R<Map<String, Object>> overview(@RequestParam(defaultValue = "7") int days,
                                           @RequestParam(required = false) String category) {
        return R.ok(healthService.overview(days, category));
    }
}
