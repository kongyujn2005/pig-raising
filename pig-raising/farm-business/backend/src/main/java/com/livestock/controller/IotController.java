package com.livestock.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.R;
import com.livestock.dto.HandleDTO;
import com.livestock.dto.IotReportDTO;
import com.livestock.entity.IotAlert;
import com.livestock.entity.IotDevice;
import com.livestock.entity.IotMetric;
import com.livestock.entity.IotRecord;
import com.livestock.entity.IotThreshold;
import com.livestock.service.IotService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/iot")
@RequiredArgsConstructor
public class IotController {

    private final IotService iotService;

    /** 传感器 / IoT 网关上报：一次可上报多个指标 */
    @PostMapping("/report")
    public R<Integer> report(@Valid @RequestBody IotReportDTO dto) {
        return R.ok(iotService.report(dto));
    }

    @GetMapping("/metric/list")
    public R<List<IotMetric>> metricList(@RequestParam(required = false) String category) {
        return R.ok(iotService.metricList(category));
    }

    @GetMapping("/device/list")
    public R<List<IotDevice>> deviceList(@RequestParam(required = false) String category,
                                         @RequestParam(required = false) Long barnId) {
        return R.ok(iotService.deviceList(category, barnId));
    }

    @GetMapping("/record/page")
    public R<Page<IotRecord>> recordPage(@RequestParam(defaultValue = "1") long current,
                                         @RequestParam(defaultValue = "20") long size,
                                         @RequestParam(required = false) String deviceNo,
                                         @RequestParam(required = false) String category,
                                         @RequestParam(required = false) Long barnId,
                                         @RequestParam(required = false) String metricCode,
                                         @RequestParam(required = false) Integer warningFlag,
                                         @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime start,
                                         @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime end) {
        return R.ok(iotService.recordPage(current, size, deviceNo, category, barnId, metricCode, warningFlag, start, end));
    }

    @GetMapping("/trend")
    public R<List<IotRecord>> trend(@RequestParam(required = false) String deviceNo,
                                    @RequestParam(required = false) String category,
                                    @RequestParam(required = false) String metricCode,
                                    @RequestParam(defaultValue = "24") int hours) {
        return R.ok(iotService.trend(deviceNo, category, metricCode, hours));
    }

    @GetMapping("/alert/page")
    public R<Page<IotAlert>> alertPage(@RequestParam(defaultValue = "1") long current,
                                       @RequestParam(defaultValue = "10") long size,
                                       @RequestParam(required = false) String category,
                                       @RequestParam(required = false) String status) {
        return R.ok(iotService.alertPage(current, size, category, status));
    }

    @PutMapping("/alert/{id}/handle")
    public R<Void> handleAlert(@PathVariable Long id, @RequestBody HandleDTO dto) {
        iotService.handleAlert(id, dto);
        return R.ok();
    }

    @GetMapping("/threshold/list")
    public R<List<IotThreshold>> thresholdList(@RequestParam(required = false) String category,
                                               @RequestParam(required = false) Long barnId) {
        return R.ok(iotService.thresholdList(category, barnId));
    }

    @PostMapping("/threshold")
    public R<Void> saveThreshold(@RequestBody IotThreshold threshold) {
        iotService.saveThreshold(threshold);
        return R.ok();
    }

    @PostMapping("/simulate")
    public R<Integer> simulate(@RequestParam(required = false) String deviceNo,
                               @RequestParam(required = false) String category,
                               @RequestParam(defaultValue = "12") int count) {
        return R.ok(iotService.simulate(deviceNo, category, count));
    }
}
