package com.livestock.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.R;
import com.livestock.dto.HandleDTO;
import com.livestock.dto.WaterReportDTO;
import com.livestock.entity.WaterAlert;
import com.livestock.entity.WaterRecord;
import com.livestock.entity.WaterThreshold;
import com.livestock.service.WaterService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/water")
@RequiredArgsConstructor
public class WaterController {

    private final WaterService waterService;

    /**
     * 传感器 / IoT 网关数据上报接口
     */
    @PostMapping("/report")
    public R<WaterRecord> report(@Valid @RequestBody WaterReportDTO dto) {
        return R.ok(waterService.report(dto));
    }

    @GetMapping("/record/page")
    public R<Page<WaterRecord>> recordPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            String deviceNo, Long barnId,
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime start,
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime end,
            Integer warningFlag) {
        return R.ok(waterService.recordPage(current, size, deviceNo, barnId, start, end, warningFlag));
    }

    @GetMapping("/trend")
    public R<List<WaterRecord>> trend(String deviceNo, Long barnId,
                                      @RequestParam(defaultValue = "24") int hours) {
        return R.ok(waterService.trend(deviceNo, barnId, hours));
    }

    @GetMapping("/alert/page")
    public R<Page<WaterAlert>> alertPage(@RequestParam(defaultValue = "1") long current,
                                         @RequestParam(defaultValue = "10") long size,
                                         String status) {
        return R.ok(waterService.alertPage(current, size, status));
    }

    @PutMapping("/alert/{id}/handle")
    public R<Void> handleAlert(@PathVariable Long id, @Valid @RequestBody HandleDTO dto) {
        waterService.handleAlert(id, dto);
        return R.ok();
    }

    @GetMapping("/threshold/list")
    public R<List<WaterThreshold>> thresholdList() {
        return R.ok(waterService.thresholdList());
    }

    @PostMapping("/threshold")
    public R<Void> saveThreshold(@RequestBody WaterThreshold threshold) {
        waterService.saveThreshold(threshold);
        return R.ok();
    }

    @PostMapping("/simulate")
    public R<Integer> simulate(Long barnId, String deviceNo,
                               @RequestParam(defaultValue = "24") int count) {
        return R.ok(waterService.simulate(barnId, deviceNo, count));
    }
}
