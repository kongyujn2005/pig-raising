package com.teamproject.monitor.api;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.teamproject.monitor.service.ControlService;

@RestController
@RequestMapping("/control")
public class ControlController {

    private final ControlService controlService;

    public ControlController(ControlService controlService) {
        this.controlService = controlService;
    }

    @GetMapping("/state")
    public Map<String, Object> state() {
        return controlService.state();
    }

    @PostMapping("/manual")
    public Map<String, Object> manual(@RequestBody ManualRequest request) {
        return controlService.manual(request.deviceIds, request.action, request.level,
                request.operator, request.reason);
    }

    @PostMapping("/unlock")
    public Map<String, Object> unlock(@RequestBody UnlockRequest request) {
        return controlService.unlock(request.houseId, request.operator);
    }

    public static class ManualRequest {
        public List<String> deviceIds;
        public String action;
        public Integer level;
        public String operator;
        public String reason;
    }

    public static class UnlockRequest {
        public String houseId;
        public String operator;
    }
}
