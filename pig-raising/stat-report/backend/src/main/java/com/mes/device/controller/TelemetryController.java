package com.mes.device.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mes.basic.entity.Device;
import com.mes.basic.entity.ProductionLine;
import com.mes.basic.mapper.DeviceMapper;
import com.mes.basic.mapper.ProductionLineMapper;
import com.mes.common.QueryHelper;
import com.mes.common.Result;
import com.mes.device.entity.DeviceTelemetry;
import com.mes.device.mapper.DeviceTelemetryMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 设备数据采集查询：最新采集值、历史曲线、分页明细
 */
@RestController
@RequestMapping("/telemetry")
public class TelemetryController {

    private final DeviceTelemetryMapper telemetryMapper;
    private final DeviceMapper deviceMapper;
    private final ProductionLineMapper lineMapper;

    public TelemetryController(DeviceTelemetryMapper telemetryMapper, DeviceMapper deviceMapper,
                               ProductionLineMapper lineMapper) {
        this.telemetryMapper = telemetryMapper;
        this.deviceMapper = deviceMapper;
        this.lineMapper = lineMapper;
    }

    /** 每台设备最新一条采集数据（看板用） */
    @GetMapping("/latest")
    public Result<List<Map<String, Object>>> latest() {
        List<DeviceTelemetry> recent = telemetryMapper.selectList(new QueryWrapper<DeviceTelemetry>()
                .orderByDesc("collect_time").last("limit 400"));
        Map<Long, DeviceTelemetry> latest = new LinkedHashMap<>();
        for (DeviceTelemetry item : recent) {
            latest.putIfAbsent(item.getDeviceId(), item);
        }
        Map<Long, Device> devices = new HashMap<>();
        for (Device device : deviceMapper.selectList(null)) {
            devices.put(device.getId(), device);
        }
        Map<Long, String> lineNames = new HashMap<>();
        for (ProductionLine line : lineMapper.selectList(null)) {
            lineNames.put(line.getId(), line.getName());
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Device device : devices.values()) {
            DeviceTelemetry item = latest.get(device.getId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("deviceId", device.getId());
            row.put("deviceCode", device.getCode());
            row.put("deviceName", device.getName());
            row.put("devType", device.getDevType());
            row.put("lineName", lineNames.get(device.getLineId()));
            row.put("status", device.getStatus());
            if (item != null) {
                row.put("temperature", item.getTemperature());
                row.put("speed", item.getSpeed());
                row.put("outputCount", item.getOutputCount());
                row.put("runSeconds", item.getRunSeconds());
                row.put("collectTime", item.getCollectTime());
            }
            rows.add(row);
        }
        return Result.ok(rows);
    }

    /** 单台设备最近采集曲线 */
    @GetMapping("/history")
    public Result<List<DeviceTelemetry>> history(@RequestParam Long deviceId,
                                                 @RequestParam(defaultValue = "30") Integer limit) {
        int size = Math.max(1, Math.min(limit, 500));
        List<DeviceTelemetry> list = telemetryMapper.selectList(new QueryWrapper<DeviceTelemetry>()
                .eq("device_id", deviceId).orderByDesc("collect_time").last("limit " + size));
        java.util.Collections.reverse(list);
        return Result.ok(list);
    }

    /** 采集数据分页明细 */
    @GetMapping("/page")
    public Result<IPage<DeviceTelemetry>> page(@RequestParam Map<String, Object> params) {
        QueryWrapper<DeviceTelemetry> wrapper = QueryHelper.wrapper(params, java.util.Collections.<String>emptySet());
        wrapper.orderByDesc("collect_time");
        return Result.ok(telemetryMapper.selectPage(QueryHelper.page(params), wrapper));
    }
}
