package com.livestock.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.BusinessException;
import com.livestock.dto.HandleDTO;
import com.livestock.dto.IotReportDTO;
import com.livestock.entity.*;
import com.livestock.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class IotService {

    private final IotMetricMapper metricMapper;
    private final IotDeviceMapper deviceMapper;
    private final IotRecordMapper recordMapper;
    private final IotThresholdMapper thresholdMapper;
    private final IotAlertMapper alertMapper;
    private final BarnMapper barnMapper;

    /**
     * 通用 IoT 上报：按设备解析品类与指标，逐条写时序并按阈值生成告警
     */
    public int report(IotReportDTO dto) {
        IotDevice device = deviceMapper.selectOne(new LambdaQueryWrapper<IotDevice>()
                .eq(IotDevice::getDeviceNo, dto.getDeviceNo()).last("limit 1"));
        String category = resolveCategory(device, dto.getBarnId());
        if (dto.getMetrics() == null || dto.getMetrics().isEmpty()) {
            throw new BusinessException("上报指标不能为空");
        }
        LocalDateTime recordTime = dto.getRecordTime() == null ? LocalDateTime.now() : dto.getRecordTime();
        Long barnId = dto.getBarnId() != null ? dto.getBarnId() : (device == null ? null : device.getBarnId());
        Long zoneId = dto.getZoneId() != null ? dto.getZoneId() : (device == null ? null : device.getZoneId());

        Map<String, IotMetric> metricMap = metricMapper.selectList(new LambdaQueryWrapper<IotMetric>()
                        .eq(IotMetric::getCategory, category))
                .stream().collect(Collectors.toMap(IotMetric::getCode, m -> m, (a, b) -> a));

        int alertCount = 0;
        for (Map.Entry<String, BigDecimal> entry : dto.getMetrics().entrySet()) {
            String code = entry.getKey();
            BigDecimal value = entry.getValue();
            if (value == null) {
                continue;
            }
            IotMetric metric = metricMap.get(code);
            if (metric == null) {
                // 品类字典中不存在该指标则跳过（避免脏数据）
                continue;
            }
            IotThreshold threshold = findThreshold(category, code, barnId);
            boolean warning = isOutOfRange(value, threshold);

            IotRecord record = new IotRecord();
            record.setDeviceNo(dto.getDeviceNo());
            record.setCategory(category);
            record.setBarnId(barnId);
            record.setZoneId(zoneId);
            record.setMetricCode(code);
            record.setMetricName(metric.getName());
            record.setMetricValue(value);
            record.setUnit(metric.getUnit());
            record.setRecordTime(recordTime);
            record.setWarningFlag(warning ? 1 : 0);
            recordMapper.insert(record);

            if (warning && threshold != null) {
                IotAlert alert = new IotAlert();
                alert.setDeviceNo(dto.getDeviceNo());
                alert.setCategory(category);
                alert.setBarnId(barnId);
                alert.setZoneId(zoneId);
                alert.setMetricCode(code);
                alert.setMetricName(metric.getName());
                boolean above = threshold.getMaxValue() != null && value.compareTo(threshold.getMaxValue()) > 0;
                alert.setAlertType(above ? "超上限" : "低于下限");
                alert.setAlertValue(value.stripTrailingZeros().toPlainString()
                        + (StringUtils.hasText(metric.getUnit()) ? " " + metric.getUnit() : ""));
                alert.setThresholdDesc((threshold.getMinValue() == null ? "-" : threshold.getMinValue().stripTrailingZeros().toPlainString())
                        + " ~ " + (threshold.getMaxValue() == null ? "-" : threshold.getMaxValue().stripTrailingZeros().toPlainString())
                        + (StringUtils.hasText(metric.getUnit()) ? " " + metric.getUnit() : ""));
                alert.setAlertTime(recordTime);
                alert.setStatus("UNHANDLED");
                alertMapper.insert(alert);
                alertCount++;
            }
        }
        if (device != null) {
            device.setLastOnline(LocalDateTime.now());
            device.setStatus("ONLINE");
            deviceMapper.updateById(device);
        }
        return alertCount;
    }

    public List<IotMetric> metricList(String category) {
        LambdaQueryWrapper<IotMetric> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(category)) {
            wrapper.eq(IotMetric::getCategory, category);
        }
        wrapper.orderByAsc(IotMetric::getCategory).orderByAsc(IotMetric::getSort);
        return metricMapper.selectList(wrapper);
    }

    public List<IotDevice> deviceList(String category, Long barnId) {
        LambdaQueryWrapper<IotDevice> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(category)) {
            wrapper.eq(IotDevice::getCategory, category);
        }
        if (barnId != null) {
            wrapper.eq(IotDevice::getBarnId, barnId);
        }
        wrapper.orderByAsc(IotDevice::getDeviceNo);
        return deviceMapper.selectList(wrapper);
    }

    public Page<IotRecord> recordPage(long current, long size, String deviceNo, String category,
                                      Long barnId, String metricCode, Integer warningFlag,
                                      LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<IotRecord> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(deviceNo)) wrapper.eq(IotRecord::getDeviceNo, deviceNo);
        if (StringUtils.hasText(category)) wrapper.eq(IotRecord::getCategory, category);
        if (barnId != null) wrapper.eq(IotRecord::getBarnId, barnId);
        if (StringUtils.hasText(metricCode)) wrapper.eq(IotRecord::getMetricCode, metricCode);
        if (warningFlag != null) wrapper.eq(IotRecord::getWarningFlag, warningFlag);
        if (start != null) wrapper.ge(IotRecord::getRecordTime, start);
        if (end != null) wrapper.le(IotRecord::getRecordTime, end);
        wrapper.orderByDesc(IotRecord::getRecordTime);
        return recordMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public List<IotRecord> trend(String deviceNo, String category, String metricCode, int hours) {
        int span = hours <= 0 ? 24 : hours;
        LambdaQueryWrapper<IotRecord> wrapper = new LambdaQueryWrapper<IotRecord>()
                .ge(IotRecord::getRecordTime, LocalDateTime.now().minusHours(span));
        if (StringUtils.hasText(deviceNo)) wrapper.eq(IotRecord::getDeviceNo, deviceNo);
        if (StringUtils.hasText(category)) wrapper.eq(IotRecord::getCategory, category);
        if (StringUtils.hasText(metricCode)) wrapper.eq(IotRecord::getMetricCode, metricCode);
        wrapper.orderByAsc(IotRecord::getRecordTime);
        return recordMapper.selectList(wrapper);
    }

    public Page<IotAlert> alertPage(long current, long size, String category, String status) {
        LambdaQueryWrapper<IotAlert> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(category)) wrapper.eq(IotAlert::getCategory, category);
        if (StringUtils.hasText(status)) wrapper.eq(IotAlert::getStatus, status);
        wrapper.orderByDesc(IotAlert::getAlertTime);
        return alertMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public void handleAlert(Long id, HandleDTO dto) {
        IotAlert alert = alertMapper.selectById(id);
        if (alert == null) {
            throw new BusinessException("告警记录不存在");
        }
        alert.setStatus("HANDLED");
        alert.setHandleRemark(dto.getHandleRemark());
        alert.setHandleTime(LocalDateTime.now());
        alertMapper.updateById(alert);
    }

    public List<IotThreshold> thresholdList(String category, Long barnId) {
        LambdaQueryWrapper<IotThreshold> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(category)) wrapper.eq(IotThreshold::getCategory, category);
        if (barnId != null) {
            wrapper.and(w -> w.eq(IotThreshold::getBarnId, barnId).or().isNull(IotThreshold::getBarnId));
        }
        wrapper.orderByAsc(IotThreshold::getCategory).orderByAsc(IotThreshold::getBarnId);
        return thresholdMapper.selectList(wrapper);
    }

    public void saveThreshold(IotThreshold threshold) {
        if (!StringUtils.hasText(threshold.getCategory()) || !StringUtils.hasText(threshold.getMetricCode())) {
            throw new BusinessException("品类与指标不能为空");
        }
        if (threshold.getId() == null) {
            if (threshold.getEnabled() == null) threshold.setEnabled(1);
            thresholdMapper.insert(threshold);
        } else {
            thresholdMapper.updateById(threshold);
        }
    }

    /**
     * 模拟设备上报：按设备已配置指标在阈值范围内生成数据，少量越限
     */
    public int simulate(String deviceNo, String category, int count) {
        IotDevice device = null;
        if (StringUtils.hasText(deviceNo)) {
            device = deviceMapper.selectOne(new LambdaQueryWrapper<IotDevice>()
                    .eq(IotDevice::getDeviceNo, deviceNo).last("limit 1"));
        }
        if (device == null && StringUtils.hasText(category)) {
            device = deviceMapper.selectList(new LambdaQueryWrapper<IotDevice>()
                            .eq(IotDevice::getCategory, category))
                    .stream().findFirst().orElse(null);
        }
        if (device == null) {
            throw new BusinessException("未找到可用设备");
        }
        String cat = device.getCategory();
        List<String> codes = Arrays.stream(device.getMetrics().split(","))
                .map(String::trim).filter(StringUtils::hasText).collect(Collectors.toList());
        Map<String, IotMetric> metricMap = metricMapper.selectList(new LambdaQueryWrapper<IotMetric>()
                        .eq(IotMetric::getCategory, cat))
                .stream().collect(Collectors.toMap(IotMetric::getCode, m -> m, (a, b) -> a));

        int total = count <= 0 ? 12 : Math.min(count, 60);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < total; i++) {
            Map<String, BigDecimal> metrics = new LinkedHashMap<>();
            for (String code : codes) {
                IotMetric metric = metricMap.get(code);
                if (metric == null) continue;
                IotThreshold threshold = findThreshold(cat, code, device.getBarnId());
                BigDecimal min = threshold != null && threshold.getMinValue() != null ? threshold.getMinValue() : BigDecimal.ZERO;
                BigDecimal max = threshold != null && threshold.getMaxValue() != null ? threshold.getMaxValue() : min.add(BigDecimal.TEN);
                double base = min.doubleValue() + random.nextDouble() * (max.doubleValue() - min.doubleValue());
                if (i % 7 == 3) {
                    base = max.doubleValue() + random.nextDouble() * (max.doubleValue() - min.doubleValue()) * 0.15;
                }
                metrics.put(code, BigDecimal.valueOf(base).setScale(2, RoundingMode.HALF_UP));
            }
            IotReportDTO dto = new IotReportDTO();
            dto.setDeviceNo(device.getDeviceNo());
            dto.setBarnId(device.getBarnId());
            dto.setZoneId(device.getZoneId());
            dto.setMetrics(metrics);
            dto.setRecordTime(LocalDateTime.now().minusMinutes((long) (total - i) * 20));
            report(dto);
        }
        return total;
    }

    private String resolveCategory(IotDevice device, Long barnId) {
        if (device != null && StringUtils.hasText(device.getCategory())) {
            return device.getCategory();
        }
        if (barnId != null) {
            Barn barn = barnMapper.selectById(barnId);
            if (barn != null && StringUtils.hasText(barn.getCategory())) {
                return barn.getCategory();
            }
        }
        return "LIVESTOCK";
    }

    private IotThreshold findThreshold(String category, String code, Long barnId) {
        if (barnId != null) {
            IotThreshold specific = thresholdMapper.selectOne(new LambdaQueryWrapper<IotThreshold>()
                    .eq(IotThreshold::getCategory, category)
                    .eq(IotThreshold::getMetricCode, code)
                    .eq(IotThreshold::getBarnId, barnId)
                    .eq(IotThreshold::getEnabled, 1)
                    .last("limit 1"));
            if (specific != null) return specific;
        }
        return thresholdMapper.selectOne(new LambdaQueryWrapper<IotThreshold>()
                .eq(IotThreshold::getCategory, category)
                .eq(IotThreshold::getMetricCode, code)
                .isNull(IotThreshold::getBarnId)
                .eq(IotThreshold::getEnabled, 1)
                .last("limit 1"));
    }

    private boolean isOutOfRange(BigDecimal value, IotThreshold threshold) {
        if (threshold == null) return false;
        if (threshold.getMinValue() != null && value.compareTo(threshold.getMinValue()) < 0) return true;
        if (threshold.getMaxValue() != null && value.compareTo(threshold.getMaxValue()) > 0) return true;
        return false;
    }
}
