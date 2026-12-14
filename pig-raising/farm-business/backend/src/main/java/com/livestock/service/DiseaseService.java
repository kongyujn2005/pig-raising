package com.livestock.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.BusinessException;
import com.livestock.dto.HandleDTO;
import com.livestock.entity.DiseaseReport;
import com.livestock.entity.Livestock;
import com.livestock.mapper.DiseaseReportMapper;
import com.livestock.mapper.LivestockMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class DiseaseService {

    private final DiseaseReportMapper diseaseMapper;
    private final LivestockMapper livestockMapper;

    public Page<DiseaseReport> page(long current, long size, String status, String keyword) {
        LambdaQueryWrapper<DiseaseReport> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(DiseaseReport::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(DiseaseReport::getReportNo, keyword)
                    .or().like(DiseaseReport::getBatchNo, keyword)
                    .or().like(DiseaseReport::getSymptoms, keyword));
        }
        wrapper.orderByDesc(DiseaseReport::getReportTime);
        return diseaseMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public DiseaseReport detail(Long id) {
        DiseaseReport report = diseaseMapper.selectById(id);
        if (report == null) {
            throw new BusinessException("上报记录不存在");
        }
        return report;
    }

    public DiseaseReport create(DiseaseReport report) {
        report.setReportNo("DR-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(100, 999));
        report.setStatus("PENDING");
        if (report.getReportTime() == null) {
            report.setReportTime(LocalDateTime.now());
        }
        if (!StringUtils.hasText(report.getReporter())) {
            report.setReporter("管理员");
        }
        // 选择畜禽个体时自动带出批次、分区
        if (report.getLivestockId() != null) {
            Livestock livestock = livestockMapper.selectById(report.getLivestockId());
            if (livestock != null) {
                if (!StringUtils.hasText(report.getBatchNo())) {
                    report.setBatchNo(livestock.getBatchNo());
                }
                if (report.getZoneId() == null) {
                    report.setZoneId(livestock.getZoneId());
                }
            }
        }
        diseaseMapper.insert(report);
        return report;
    }

    public void handle(Long id, HandleDTO dto) {
        DiseaseReport report = detail(id);
        if ("HANDLED".equals(report.getStatus())) {
            throw new BusinessException("该上报已处置");
        }
        report.setStatus("HANDLED");
        report.setHandleRemark(dto.getHandleRemark());
        report.setHandleTime(LocalDateTime.now());
        diseaseMapper.updateById(report);
    }
}
