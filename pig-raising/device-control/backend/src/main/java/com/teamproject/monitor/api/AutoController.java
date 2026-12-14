package com.teamproject.monitor.api;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.teamproject.monitor.model.ExecutionLog;
import com.teamproject.monitor.service.AutoControlService;

@RestController
@RequestMapping("/auto")
public class AutoController {

    private final AutoControlService autoControlService;

    public AutoController(AutoControlService autoControlService) {
        this.autoControlService = autoControlService;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return autoControlService.status();
    }

    @GetMapping("/logs")
    public List<ExecutionLog> logs(@RequestParam(defaultValue = "60") int limit) {
        return autoControlService.logs(limit);
    }

    @GetMapping("/trace/{logId}")
    public Map<String, Object> trace(@PathVariable String logId) {
        return autoControlService.trace(logId);
    }

    @PostMapping("/simulate")
    public Map<String, Object> simulate(@RequestBody SimulateRequest request) {
        return autoControlService.simulate(request.houseId, request.temperature,
                request.metric, request.value);
    }

    public static class SimulateRequest {
        public String houseId;
        public Double temperature;
        public String metric;
        public Double value;
    }
}
