package com.livestock.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.R;
import com.livestock.entity.Barn;
import com.livestock.service.BarnService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/barn")
@RequiredArgsConstructor
public class BarnController {

    private final BarnService barnService;

    @GetMapping("/page")
    public R<Page<Barn>> page(@RequestParam(defaultValue = "1") long current,
                              @RequestParam(defaultValue = "10") long size,
                              String keyword, String status, String category) {
        return R.ok(barnService.page(current, size, keyword, status, category));
    }

    @GetMapping("/list")
    public R<List<Barn>> list(String category) {
        return R.ok(barnService.list(category));
    }

    @PostMapping
    public R<Void> create(@Valid @RequestBody Barn barn) {
        if (!org.springframework.util.StringUtils.hasText(barn.getCategory())) {
            barn.setCategory("LIVESTOCK");
        }
        barnService.create(barn);
        return R.ok();
    }

    @PutMapping
    public R<Void> update(@Valid @RequestBody Barn barn) {
        barnService.update(barn);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        barnService.delete(id);
        return R.ok();
    }
}
