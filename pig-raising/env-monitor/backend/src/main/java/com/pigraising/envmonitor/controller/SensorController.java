package com.pigraising.envmonitor.controller;

import com.pigraising.envmonitor.common.Result;
import com.pigraising.envmonitor.entity.Sensor;
import com.pigraising.envmonitor.service.SensorService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 传感器台账
 */
@RestController
@RequestMapping("/sensors")
@RequiredArgsConstructor
public class SensorController {

    private final SensorService sensorService;

    @GetMapping
    public Result<List<Sensor>> list() {
        return Result.success(sensorService.listSensors());
    }
}
