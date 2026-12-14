package com.teamproject.monitor.api;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.teamproject.monitor.service.MonitorService;

@RestController
@RequestMapping("/monitor")
public class MonitorController {

    private final MonitorService monitorService;

    public MonitorController(MonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @GetMapping("/snapshot")
    public Map<String, Object> snapshot() {
        return monitorService.snapshot();
    }

    @GetMapping("/telemetry")
    public Map<String, Object> telemetry(@RequestParam(required = false, defaultValue = "HOUSE-1") String houseId) {
        return monitorService.telemetry(houseId);
    }
}
