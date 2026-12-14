package com.teamproject.monitor.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.teamproject.monitor.model.Alarm;
import com.teamproject.monitor.service.AlarmService;

@RestController
@RequestMapping("/alarms")
public class AlarmController {

    private final AlarmService alarmService;

    public AlarmController(AlarmService alarmService) {
        this.alarmService = alarmService;
    }

    @GetMapping
    public List<Alarm> list(@RequestParam(required = false) String status,
                            @RequestParam(required = false) String level) {
        return alarmService.list(status, level);
    }

    @PostMapping("/{id}/ack")
    public Alarm ack(@PathVariable String id) {
        return alarmService.ack(id);
    }

    @PostMapping("/{id}/resolve")
    public Alarm resolve(@PathVariable String id) {
        return alarmService.resolve(id);
    }

    @PostMapping("/{id}/workorder")
    public Alarm workOrder(@PathVariable String id) {
        return alarmService.workOrder(id);
    }
}
