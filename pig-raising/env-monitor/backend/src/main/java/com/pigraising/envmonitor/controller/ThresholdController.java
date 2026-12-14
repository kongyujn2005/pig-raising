package com.pigraising.envmonitor.controller;

import com.pigraising.envmonitor.common.Result;
import com.pigraising.envmonitor.dto.ThresholdUpdateRequest;
import com.pigraising.envmonitor.entity.Threshold;
import com.pigraising.envmonitor.entity.ThresholdTemplate;
import com.pigraising.envmonitor.service.ThresholdService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 阈值配置与阈值模板
 */
@RestController
@RequiredArgsConstructor
public class ThresholdController {

    private final ThresholdService thresholdService;

    @GetMapping("/thresholds")
    public Result<List<Threshold>> thresholds() {
        return Result.success(thresholdService.listThresholds());
    }

    @GetMapping("/threshold/templates")
    public Result<List<ThresholdTemplate>> templates() {
        return Result.success(thresholdService.listTemplates());
    }

    /**
     * 更新阈值上下限，请求体 {"min":18,"max":28,"unit":"℃","level":"一般","updatedBy":"陶玮"}
     */
    @PutMapping("/thresholds/{id}")
    public Result<Threshold> update(@PathVariable Long id,
                                    @Valid @RequestBody ThresholdUpdateRequest request) {
        if (request.getMin() >= request.getMax()) {
            return Result.error(400, "下限必须小于上限");
        }

        Threshold threshold = thresholdService.updateThreshold(id, request);
        if (threshold == null) {
            return Result.error(404, "阈值配置不存在：" + id);
        }
        return Result.success(threshold);
    }
}
