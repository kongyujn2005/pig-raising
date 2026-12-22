package com.smartfarm.warning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartfarm.warning.common.BusinessException;
import com.smartfarm.warning.common.PageResult;
import com.smartfarm.warning.dto.SensorReportDTO;
import com.smartfarm.warning.dto.SimulateDTO;
import com.smartfarm.warning.entity.AlarmRecord;
import com.smartfarm.warning.entity.Barn;
import com.smartfarm.warning.entity.SensorData;
import com.smartfarm.warning.entity.SensorDevice;
import com.smartfarm.warning.entity.WarnRule;
import com.smartfarm.warning.mapper.BarnMapper;
import com.smartfarm.warning.mapper.SensorDataMapper;
import com.smartfarm.warning.mapper.SensorDeviceMapper;
import com.smartfarm.warning.mapper.WarnRuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 传感器数据接入：接收设备上报、模拟上报、实时数据查询
 */
@Service
@RequiredArgsConstructor
public class SensorService {

    private final SensorDeviceMapper deviceMapper;
    private final SensorDataMapper dataMapper;
    private final BarnMapper barnMapper;
    private final WarnRuleMapper ruleMapper;
    private final AlarmJudgeService judgeService;

    /**
     * HTTP 接口接收传感器上报数据（真实设备或模拟器均走此入口）
     */
    @Transactional
    public Map<String, Object> report(SensorReportDTO dto) {
        SensorDevice device = deviceMapper.selectOne(new LambdaQueryWrapper<SensorDevice>()
                .eq(SensorDevice::getDeviceCode, dto.getDeviceCode())
                .last("limit 1"));
        if (device == null) {
            throw new BusinessException("设备不存在：" + dto.getDeviceCode());
        }
        if (device.getStatus() != null && device.getStatus() == 0) {
            throw new BusinessException("设备已离线：" + device.getDeviceName());
        }
        Barn barn = barnMapper.selectById(device.getBarnId());

        SensorData data = new SensorData();
        data.setDeviceCode(device.getDeviceCode());
        data.setBarnId(device.getBarnId());
        data.setMetric(device.getMetric());
        data.setMetricName(device.getMetricName());
        data.setUnit(device.getUnit());
        data.setValue(dto.getValue());
        data.setCollectTime(dto.getCollectTime() == null ? LocalDateTime.now() : dto.getCollectTime());
        dataMapper.insert(data);

        List<AlarmRecord> alarms = judgeService.judge(device, data,
                barn == null ? null : barn.getBarnName(),
                barn == null ? null : barn.getLivestockType());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("data", data);
        result.put("alarmCount", alarms.size());
        result.put("alarms", alarms);
        return result;
    }

    /**
     * 模拟设备批量上报，用于演示与测试
     */
    @Transactional
    public Map<String, Object> simulate(SimulateDTO dto) {
        List<SensorDevice> devices = deviceMapper.selectList(new LambdaQueryWrapper<SensorDevice>()
                .eq(SensorDevice::getStatus, 1));
        if (devices.isEmpty()) {
            throw new BusinessException("暂无在线设备");
        }
        List<WarnRule> rules = ruleMapper.selectList(new LambdaQueryWrapper<WarnRule>()
                .eq(WarnRule::getEnabled, 1));
        Integer countParam = dto.getCount();
        int count = countParam == null ? 5 : Math.min(Math.max(countParam, 1), 50);

        List<Map<String, Object>> reports = new ArrayList<>();
        List<AlarmRecord> allAlarms = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            SensorDevice device = selectDevice(devices, dto.getDeviceCode());
            Barn barn = barnMapper.selectById(device.getBarnId());
            String livestockType = barn == null ? null : barn.getLivestockType();
            WarnRule rule = matchRule(rules, device, livestockType);
            BigDecimal value = randomValue(rule);
            SensorData data = new SensorData();
            data.setDeviceCode(device.getDeviceCode());
            data.setBarnId(device.getBarnId());
            data.setMetric(device.getMetric());
            data.setMetricName(device.getMetricName());
            data.setUnit(device.getUnit());
            data.setValue(value);
            data.setCollectTime(LocalDateTime.now());
            dataMapper.insert(data);

            List<AlarmRecord> alarms = judgeService.judge(device, data,
                    barn == null ? null : barn.getBarnName(), livestockType);
            allAlarms.addAll(alarms);

            Map<String, Object> report = new LinkedHashMap<>();
            report.put("deviceCode", device.getDeviceCode());
            report.put("deviceName", device.getDeviceName());
            report.put("barnName", barn == null ? "" : barn.getBarnName());
            report.put("metricName", device.getMetricName());
            report.put("value", value);
            report.put("unit", device.getUnit());
            report.put("collectTime", data.getCollectTime());
            report.put("alarmCount", alarms.size());
            reports.add(report);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", reports.size());
        result.put("alarmCount", allAlarms.size());
        result.put("reports", reports);
        result.put("alarms", allAlarms);
        return result;
    }

    /**
     * 各设备最新监测数据（含阈值与状态）
     */
    public List<Map<String, Object>> latest(Long barnId) {
        List<SensorDevice> devices = deviceMapper.selectList(new LambdaQueryWrapper<SensorDevice>()
                .eq(barnId != null, SensorDevice::getBarnId, barnId)
                .orderByAsc(SensorDevice::getBarnId, SensorDevice::getId));
        Map<String, Map<String, Object>> latestMap = dataMapper.selectLatestByBarn(barnId).stream()
                .collect(Collectors.toMap(m -> String.valueOf(m.get("device_code")), Function.identity(),
                        (a, b) -> a));
        Map<Long, Barn> barnMap = barnMapper.selectList(null).stream()
                .collect(Collectors.toMap(Barn::getId, Function.identity(), (a, b) -> a));
        List<WarnRule> rules = ruleMapper.selectList(new LambdaQueryWrapper<WarnRule>()
                .eq(WarnRule::getEnabled, 1));

        List<Map<String, Object>> result = new ArrayList<>();
        for (SensorDevice device : devices) {
            Barn barn = barnMap.get(device.getBarnId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("deviceCode", device.getDeviceCode());
            row.put("deviceName", device.getDeviceName());
            row.put("barnId", device.getBarnId());
            row.put("barnName", barn == null ? "" : barn.getBarnName());
            row.put("metric", device.getMetric());
            row.put("metricName", device.getMetricName());
            row.put("unit", device.getUnit());
            row.put("status", device.getStatus());

            Map<String, Object> latest = latestMap.get(device.getDeviceCode());
            BigDecimal value = latest == null ? null : toDecimal(latest.get("value"));
            row.put("value", value);
            row.put("collectTime", latest == null ? null : latest.get("collect_time"));

            WarnRule rule = matchRule(rules, device, barn == null ? null : barn.getLivestockType());
            row.put("warnMin", rule == null ? null : rule.getWarnMin());
            row.put("warnMax", rule == null ? null : rule.getWarnMax());
            String state = "暂无数据";
            if (value != null && rule != null) {
                if (value.compareTo(rule.getWarnMax()) > 0) {
                    state = "偏高";
                } else if (value.compareTo(rule.getWarnMin()) < 0) {
                    state = "偏低";
                } else {
                    state = "正常";
                }
            } else if (value != null) {
                state = "正常";
            }
            row.put("state", state);
            result.add(row);
        }
        return result;
    }

    public PageResult<SensorData> dataPage(long page, long size, Long barnId, String metric, String deviceCode) {
        Page<SensorData> p = dataMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<SensorData>()
                        .eq(barnId != null, SensorData::getBarnId, barnId)
                        .eq(metric != null && !metric.isEmpty(), SensorData::getMetric, metric)
                        .eq(deviceCode != null && !deviceCode.isEmpty(), SensorData::getDeviceCode, deviceCode)
                        .orderByDesc(SensorData::getId));
        return new PageResult<>(p.getTotal(), p.getRecords());
    }

    public List<SensorDevice> devices(Long barnId) {
        return deviceMapper.selectList(new LambdaQueryWrapper<SensorDevice>()
                .eq(barnId != null, SensorDevice::getBarnId, barnId)
                .orderByAsc(SensorDevice::getId));
    }

    private SensorDevice selectDevice(List<SensorDevice> devices, String deviceCode) {
        if (deviceCode != null && !deviceCode.isEmpty()) {
            return devices.stream().filter(d -> deviceCode.equals(d.getDeviceCode())).findFirst()
                    .orElseThrow(() -> new BusinessException("设备不存在或已离线：" + deviceCode));
        }
        return devices.get(ThreadLocalRandom.current().nextInt(devices.size()));
    }

    private WarnRule matchRule(List<WarnRule> rules, SensorDevice device, String livestockType) {
        WarnRule livestockRule = null;
        WarnRule globalRule = null;
        for (WarnRule rule : rules) {
            if (!rule.getMetric().equals(device.getMetric())) {
                continue;
            }
            boolean typeEmpty = rule.getLivestockType() == null || rule.getLivestockType().isEmpty();
            boolean typeMatches = typeEmpty
                    || (livestockType != null && rule.getLivestockType().equals(livestockType));
            if (!typeMatches) {
                continue;
            }
            if (rule.getBarnId() != null && rule.getBarnId().equals(device.getBarnId())) {
                return rule;
            }
            if (rule.getBarnId() == null) {
                if (!typeEmpty) {
                    if (livestockRule == null) {
                        livestockRule = rule;
                    }
                } else if (globalRule == null) {
                    globalRule = rule;
                }
            }
        }
        return livestockRule != null ? livestockRule : globalRule;
    }

    private BigDecimal randomValue(WarnRule rule) {
        double value;
        if (rule == null) {
            value = 20 + ThreadLocalRandom.current().nextDouble(-3, 3);
        } else {
            double min = rule.getWarnMin().doubleValue();
            double max = rule.getWarnMax().doubleValue();
            boolean normal = ThreadLocalRandom.current().nextInt(100) < 65;
            if (normal) {
                double lower = min == 0 ? max * 0.1 : min + (max - min) * 0.1;
                double upper = max - (max - min) * 0.1;
                value = lower + ThreadLocalRandom.current().nextDouble() * (upper - lower);
            } else {
                boolean high = min == 0 || ThreadLocalRandom.current().nextBoolean();
                double bound = high ? max : min;
                double ratio = ThreadLocalRandom.current().nextDouble(0.05, 0.85);
                value = high ? bound * (1 + ratio) : bound * (1 - ratio);
                if (value < 0) {
                    value = 0;
                }
            }
        }
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        return new BigDecimal(value.toString());
    }
}
