package com.teamproject.monitor.api;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.teamproject.monitor.service.MonitorService;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final MonitorService monitorService;

    public DashboardController(MonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return monitorService.overview();
    }
}
