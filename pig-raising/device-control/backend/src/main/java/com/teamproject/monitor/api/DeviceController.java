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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.teamproject.monitor.model.Device;
import com.teamproject.monitor.service.DeviceService;

@RestController
@RequestMapping("/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping
    public List<Device> list(@RequestParam(required = false) String houseId,
                             @RequestParam(required = false) String type,
                             @RequestParam(required = false) String status,
                             @RequestParam(required = false) String keyword,
                             @RequestParam(required = false) String category,
                             @RequestParam(required = false) String species) {
        return deviceService.list(houseId, type, status, keyword, category, species);
    }

    @GetMapping("/meta")
    public Map<String, Object> meta() {
        return deviceService.meta();
    }

    @GetMapping("/{id}")
    public Device get(@PathVariable String id) {
        return deviceService.get(id);
    }

    @PostMapping
    public Device create(@RequestBody Device device) {
        return deviceService.create(device);
    }

    @PutMapping("/{id}")
    public Device update(@PathVariable String id, @RequestBody Device device) {
        return deviceService.update(id, device);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable String id) {
        deviceService.delete(id);
        return Map.of("success", true, "message", "设备已删除");
    }

    @PostMapping("/{id}/fault")
    public Device fault(@PathVariable String id, @RequestBody(required = false) FaultRequest request) {
        return deviceService.fault(id, request == null ? null : request.reason);
    }

    @PostMapping("/{id}/recover")
    public Device recover(@PathVariable String id) {
        return deviceService.recover(id);
    }

    public static class FaultRequest {
        public String reason;
    }
}
