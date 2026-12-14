package com.pigraising.envmonitor.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.envmonitor.dto.ThresholdUpdateRequest;
import com.pigraising.envmonitor.entity.Threshold;
import com.pigraising.envmonitor.entity.ThresholdTemplate;
import com.pigraising.envmonitor.mapper.ThresholdMapper;
import com.pigraising.envmonitor.mapper.ThresholdTemplateMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 阈值配置与阈值模板
 */
@Service
@RequiredArgsConstructor
public class ThresholdService {

    private final ThresholdMapper thresholdMapper;
    private final ThresholdTemplateMapper thresholdTemplateMapper;

    public List<Threshold> listThresholds() {
        return thresholdMapper.selectList(Wrappers.<Threshold>lambdaQuery()
                .orderByAsc(Threshold::getBarn)
                .orderByAsc(Threshold::getId));
    }

    public List<ThresholdTemplate> listTemplates() {
        return thresholdTemplateMapper.selectList(Wrappers.<ThresholdTemplate>lambdaQuery()
                .orderByDesc(ThresholdTemplate::getUpdatedAt));
    }

    /**
     * 更新阈值上下限与告警等级
     *
     * @return 更新后的阈值，阈值不存在返回 null
     */
    public Threshold updateThreshold(Long id, ThresholdUpdateRequest request) {
        Threshold threshold = thresholdMapper.selectById(id);
        if (threshold == null) {
            return null;
        }
        threshold.setMin(request.getMin());
        threshold.setMax(request.getMax());
        if (StringUtils.hasText(request.getUnit())) {
            threshold.setUnit(request.getUnit());
        }
        if (StringUtils.hasText(request.getLevel())) {
            threshold.setLevel(request.getLevel());
        }
        threshold.setUpdatedBy(StringUtils.hasText(request.getUpdatedBy()) ? request.getUpdatedBy() : "system");
        threshold.setUpdatedAt(LocalDateTime.now());
        thresholdMapper.updateById(threshold);
        return threshold;
    }
}
