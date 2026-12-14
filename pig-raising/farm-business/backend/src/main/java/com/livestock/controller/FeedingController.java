package com.livestock.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.R;
import com.livestock.entity.FeedingPlan;
import com.livestock.entity.FeedingRecord;
import com.livestock.service.FeedingService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/feeding")
@RequiredArgsConstructor
public class FeedingController {

    private final FeedingService feedingService;

    @GetMapping("/plan/page")
    public R<Page<FeedingPlan>> planPage(@RequestParam(defaultValue = "1") long current,
                                         @RequestParam(defaultValue = "10") long size,
                                         Long zoneId, String status, String keyword) {
        return R.ok(feedingService.planPage(current, size, zoneId, status, keyword));
    }

    @PostMapping("/plan")
    public R<Void> createPlan(@RequestBody FeedingPlan plan) {
        feedingService.createPlan(plan);
        return R.ok();
    }

    @PutMapping("/plan")
    public R<Void> updatePlan(@RequestBody FeedingPlan plan) {
        feedingService.updatePlan(plan);
        return R.ok();
    }

    @DeleteMapping("/plan/{id}")
    public R<Void> deletePlan(@PathVariable Long id) {
        feedingService.deletePlan(id);
        return R.ok();
    }

    @PostMapping("/plan/{id}/execute")
    public R<FeedingRecord> executePlan(@PathVariable Long id,
                                        @RequestParam(required = false) String operator) {
        return R.ok(feedingService.executePlan(id, operator));
    }

    @GetMapping("/record/page")
    public R<Page<FeedingRecord>> recordPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            Long zoneId,
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime start,
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime end,
            String source) {
        return R.ok(feedingService.recordPage(current, size, zoneId, start, end, source));
    }

    @PostMapping("/record")
    public R<FeedingRecord> createRecord(@RequestBody FeedingRecord record) {
        return R.ok(feedingService.createRecord(record));
    }

    @DeleteMapping("/record/{id}")
    public R<Void> deleteRecord(@PathVariable Long id) {
        feedingService.deleteRecord(id);
        return R.ok();
    }

    @GetMapping("/stats")
    public R<List<Map<String, Object>>> stats(@RequestParam(defaultValue = "7") int days) {
        return R.ok(feedingService.stats(days));
    }

    @GetMapping("/anomaly")
    public R<List<Map<String, Object>>> anomaly() {
        return R.ok(feedingService.anomaly());
    }
}
