package com.livestock.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.BusinessException;
import com.livestock.dto.HandleDTO;
import com.livestock.dto.WaterReportDTO;
import com.livestock.entity.WaterAlert;
import com.livestock.entity.WaterRecord;
import com.livestock.entity.WaterThreshold;
import com.livestock.mapper.WaterAlertMapper;
import com.livestock.mapper.WaterRecordMapper;
import com.livestock.mapper.WaterThresholdMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class WaterService {

    private final WaterRecordMapper recordMapper;
    private final WaterAlertMapper alertMapper;
    private final WaterThresholdMapper thresholdMapper;

    /**
     * 接收饮水传感器 / IoT 网关上报的数据，超阈值时自动生成异常记录与告警
     */
    public WaterRecord report(WaterReportDTO dto) {
        LocalDateTime recordTime = dto.getRecordTime() == null ? LocalDateTime.now() : dto.getRecordTime();
        WaterRecord record = new WaterRecord();
        record.setDeviceNo(dto.getDeviceNo());
        record.setBarnId(dto.getBarnId());
        record.setZoneId(dto.getZoneId());
        record.setFlow(dto.getFlow());
        record.setWaterTemp(dto.getWaterTemp());
        record.setQuality(dto.getQuality());
        record.setRecordTime(recordTime);

        WaterThreshold threshold = thresholdMapper.selectOne(new LambdaQueryWrapper<WaterThreshold>()
                .eq(WaterThreshold::getBarnId, dto.getBarnId())
                .eq(WaterThreshold::getEnabled, 1)
                .last("limit 1"));

        List<WaterAlert> alerts = new ArrayList<>();
        if (threshold != null) {
            checkAlert(alerts, record, "流量超限", dto.getFlow(),
                    threshold.getFlowMin(), threshold.getFlowMax(), "L/min");
            checkAlert(alerts, record, "水温超限", dto.getWaterTemp(),
                    threshold.getTempMin(), threshold.getTempMax(), "℃");
            checkAlert(alerts, record, "水质超限", dto.getQuality(),
                    threshold.getQualityMin(), threshold.getQualityMax(), "mg/L");
        }
        record.setWarningFlag(alerts.isEmpty() ? 0 : 1);
        recordMapper.insert(record);

        for (WaterAlert alert : alerts) {
            alert.setAlertTime(recordTime);
            alert.setStatus("UNHANDLED");
            alertMapper.insert(alert);
        }
        return record;
    }

    public Page<WaterRecord> recordPage(long current, long size, String deviceNo, Long barnId,
                                        LocalDateTime start, LocalDateTime end, Integer warningFlag) {
        LambdaQueryWrapper<WaterRecord> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(deviceNo)) {
            wrapper.eq(WaterRecord::getDeviceNo, deviceNo);
        }
        if (barnId != null) {
            wrapper.eq(WaterRecord::getBarnId, barnId);
        }
        if (start != null) {
            wrapper.ge(WaterRecord::getRecordTime, start);
        }
        if (end != null) {
            wrapper.le(WaterRecord::getRecordTime, end);
        }
        if (warningFlag != null) {
            wrapper.eq(WaterRecord::getWarningFlag, warningFlag);
        }
        wrapper.orderByDesc(WaterRecord::getRecordTime);
        return recordMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public List<WaterRecord> trend(String deviceNo, Long barnId, int hours) {
        int span = hours <= 0 ? 24 : hours;
        LambdaQueryWrapper<WaterRecord> wrapper = new LambdaQueryWrapper<WaterRecord>()
                .ge(WaterRecord::getRecordTime, LocalDateTime.now().minusHours(span));
        if (StringUtils.hasText(deviceNo)) {
            wrapper.eq(WaterRecord::getDeviceNo, deviceNo);
        }
        if (barnId != null) {
            wrapper.eq(WaterRecord::getBarnId, barnId);
        }
        wrapper.orderByAsc(WaterRecord::getRecordTime);
        return recordMapper.selectList(wrapper);
    }

    public Page<WaterAlert> alertPage(long current, long size, String status) {
        LambdaQueryWrapper<WaterAlert> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(WaterAlert::getStatus, status);
        }
        wrapper.orderByDesc(WaterAlert::getAlertTime);
        return alertMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public void handleAlert(Long id, HandleDTO dto) {
        WaterAlert alert = alertMapper.selectById(id);
        if (alert == null) {
            throw new BusinessException("告警记录不存在");
        }
        alert.setStatus("HANDLED");
        alert.setHandleRemark(dto.getHandleRemark());
        alert.setHandleTime(LocalDateTime.now());
        alertMapper.updateById(alert);
    }

    public List<WaterThreshold> thresholdList() {
        return thresholdMapper.selectList(new LambdaQueryWrapper<WaterThreshold>()
                .orderByAsc(WaterThreshold::getBarnId));
    }

    public void saveThreshold(WaterThreshold threshold) {
        if (threshold.getBarnId() == null) {
            throw new BusinessException("请选择栏舍");
        }
        if (threshold.getId() == null) {
            Long count = thresholdMapper.selectCount(new LambdaQueryWrapper<WaterThreshold>()
                    .eq(WaterThreshold::getBarnId, threshold.getBarnId()));
            if (count > 0) {
                throw new BusinessException("该栏舍已配置阈值，请直接编辑");
            }
            if (threshold.getEnabled() == null) {
                threshold.setEnabled(1);
            }
            thresholdMapper.insert(threshold);
        } else {
            thresholdMapper.updateById(threshold);
        }
    }

    /**
     * 模拟设备上报，便于无传感器环境下演示
     */
    public int simulate(Long barnId, String deviceNo, int count) {
        if (barnId == null) {
            throw new BusinessException("请选择栏舍");
        }
        int total = count <= 0 ? 24 : Math.min(count, 200);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < total; i++) {
            WaterReportDTO dto = new WaterReportDTO();
            dto.setDeviceNo(StringUtils.hasText(deviceNo) ? deviceNo : "DEV-001");
            dto.setBarnId(barnId);
            double flow = 15 + random.nextDouble(0, 14);
            double temp = 12 + random.nextDouble(0, 12);
            double quality = 300 + random.nextDouble(0, 500);
            // 制造少量超阈值数据
            if (i % 11 == 5) {
                flow = 31 + random.nextDouble(0, 6);
            }
            if (i % 13 == 7) {
                temp = 25.5 + random.nextDouble(0, 2);
            }
            dto.setFlow(BigDecimal.valueOf(flow).setScale(2, RoundingMode.HALF_UP));
            dto.setWaterTemp(BigDecimal.valueOf(temp).setScale(2, RoundingMode.HALF_UP));
            dto.setQuality(BigDecimal.valueOf(quality).setScale(2, RoundingMode.HALF_UP));
            dto.setRecordTime(LocalDateTime.now().minusMinutes((long) (total - i) * 15));
            report(dto);
        }
        return total;
    }

    private void checkAlert(List<WaterAlert> alerts, WaterRecord record, String type, BigDecimal value,
                            BigDecimal min, BigDecimal max, String unit) {
        if (value == null) {
            return;
        }
        boolean below = min != null && value.compareTo(min) < 0;
        boolean above = max != null && value.compareTo(max) > 0;
        if (!below && !above) {
            return;
        }
        WaterAlert alert = new WaterAlert();
        alert.setDeviceNo(record.getDeviceNo());
        alert.setBarnId(record.getBarnId());
        alert.setZoneId(record.getZoneId());
        alert.setAlertType(type);
        alert.setAlertValue(value.stripTrailingZeros().toPlainString() + " " + unit);
        alert.setThresholdDesc((min == null ? "-" : min.stripTrailingZeros().toPlainString())
                + " ~ " + (max == null ? "-" : max.stripTrailingZeros().toPlainString()) + " " + unit);
        alerts.add(alert);
    }
}
