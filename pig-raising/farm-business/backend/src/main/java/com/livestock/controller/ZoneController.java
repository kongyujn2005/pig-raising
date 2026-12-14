package com.livestock.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.R;
import com.livestock.entity.Zone;
import com.livestock.service.ZoneService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/zone")
@RequiredArgsConstructor
public class ZoneController {

    private final ZoneService zoneService;

    @GetMapping("/page")
    public R<Page<Zone>> page(@RequestParam(defaultValue = "1") long current,
                              @RequestParam(defaultValue = "10") long size,
                              Long barnId, String keyword) {
        return R.ok(zoneService.page(current, size, barnId, keyword));
    }

    @GetMapping("/list")
    public R<List<Zone>> list(Long barnId) {
        return R.ok(zoneService.list(barnId));
    }

    @PostMapping
    public R<Void> create(@Valid @RequestBody Zone zone) {
        zoneService.create(zone);
        return R.ok();
    }

    @PutMapping
    public R<Void> update(@Valid @RequestBody Zone zone) {
        zoneService.update(zone);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        zoneService.delete(id);
        return R.ok();
    }
}
