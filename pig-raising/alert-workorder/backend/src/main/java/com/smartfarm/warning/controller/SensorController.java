package com.smartfarm.warning.controller;

import com.smartfarm.warning.common.PageResult;
import com.smartfarm.warning.common.Result;
import com.smartfarm.warning.dto.SensorReportDTO;
import com.smartfarm.warning.dto.SimulateDTO;
import com.smartfarm.warning.entity.SensorData;
import com.smartfarm.warning.entity.SensorDevice;
import com.smartfarm.warning.service.SensorService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 数据接入模块：HTTP 接收传感器数据（模拟设备上报）
 */
@RestController
@RequestMapping("/sensor")
@RequiredArgsConstructor
public class SensorController {

    private final SensorService sensorService;

    @PostMapping("/report")
    public Result<Map<String, Object>> report(@Valid @RequestBody SensorReportDTO dto) {
        return Result.success(sensorService.report(dto));
    }

    @PostMapping("/simulate")
    public Result<Map<String, Object>> simulate(@RequestBody(required = false) SimulateDTO dto) {
        return Result.success(sensorService.simulate(dto == null ? new SimulateDTO() : dto));
    }

    @GetMapping("/latest")
    public Result<List<Map<String, Object>>> latest(@RequestParam(required = false) Long barnId) {
        return Result.success(sensorService.latest(barnId));
    }

    @GetMapping("/data")
    public Result<PageResult<SensorData>> data(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) Long barnId,
                                               @RequestParam(required = false) String metric,
                                               @RequestParam(required = false) String deviceCode) {
        return Result.success(sensorService.dataPage(page, size, barnId, metric, deviceCode));
    }

    @GetMapping("/devices")
    public Result<List<SensorDevice>> devices(@RequestParam(required = false) Long barnId) {
        return Result.success(sensorService.devices(barnId));
    }
}
