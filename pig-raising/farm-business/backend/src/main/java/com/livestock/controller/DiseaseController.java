package com.livestock.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.R;
import com.livestock.dto.HandleDTO;
import com.livestock.entity.DiseaseReport;
import com.livestock.service.DiseaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/disease")
@RequiredArgsConstructor
public class DiseaseController {

    private final DiseaseService diseaseService;

    @GetMapping("/page")
    public R<Page<DiseaseReport>> page(@RequestParam(defaultValue = "1") long current,
                                       @RequestParam(defaultValue = "10") long size,
                                       String status, String keyword) {
        return R.ok(diseaseService.page(current, size, status, keyword));
    }

    @GetMapping("/{id}")
    public R<DiseaseReport> detail(@PathVariable Long id) {
        return R.ok(diseaseService.detail(id));
    }

    @PostMapping
    public R<DiseaseReport> create(@RequestBody DiseaseReport report) {
        return R.ok(diseaseService.create(report));
    }

    @PutMapping("/{id}/handle")
    public R<Void> handle(@PathVariable Long id, @Valid @RequestBody HandleDTO dto) {
        diseaseService.handle(id, dto);
        return R.ok();
    }
}
