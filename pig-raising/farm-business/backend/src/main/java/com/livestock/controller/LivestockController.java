package com.livestock.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.R;
import com.livestock.dto.StatusChangeDTO;
import com.livestock.dto.TransferDTO;
import com.livestock.entity.Livestock;
import com.livestock.entity.LivestockChange;
import com.livestock.service.LivestockService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/livestock")
@RequiredArgsConstructor
public class LivestockController {

    private final LivestockService livestockService;

    @GetMapping("/page")
    public R<Page<Livestock>> page(@RequestParam(defaultValue = "1") long current,
                                   @RequestParam(defaultValue = "10") long size,
                                   String earTag, String batchNo, Long zoneId, String status,
                                   String category, String variety) {
        return R.ok(livestockService.page(current, size, earTag, batchNo, zoneId, status, category, variety));
    }

    @GetMapping("/list")
    public R<List<Livestock>> list(String status, String category) {
        return R.ok(livestockService.list(status, category));
    }

    @PostMapping
    public R<Void> create(@Valid @RequestBody Livestock livestock) {
        if (!org.springframework.util.StringUtils.hasText(livestock.getCategory())) {
            livestock.setCategory("LIVESTOCK");
        }
        livestockService.create(livestock);
        return R.ok();
    }

    @PutMapping
    public R<Void> update(@Valid @RequestBody Livestock livestock) {
        livestockService.update(livestock);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        livestockService.delete(id);
        return R.ok();
    }

    @PostMapping("/transfer")
    public R<Integer> transfer(@Valid @RequestBody TransferDTO dto) {
        return R.ok(livestockService.transfer(dto));
    }

    @PostMapping("/exit")
    public R<Integer> exit(@Valid @RequestBody StatusChangeDTO dto) {
        return R.ok(livestockService.changeStatus(dto, "EXIT"));
    }

    @PostMapping("/death")
    public R<Integer> death(@Valid @RequestBody StatusChangeDTO dto) {
        return R.ok(livestockService.changeStatus(dto, "DEATH"));
    }

    @GetMapping("/{id}/history")
    public R<List<Map<String, Object>>> history(@PathVariable Long id) {
        return R.ok(livestockService.history(id));
    }

    @PostMapping("/import")
    public R<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) {
        return R.ok(livestockService.importExcel(file));
    }

    @GetMapping("/export")
    public void export(HttpServletResponse response) {
        livestockService.exportExcel(response);
    }

    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        livestockService.downloadTemplate(response);
    }
}
