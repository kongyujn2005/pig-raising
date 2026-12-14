package com.pigraising.envmonitor.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pigraising.envmonitor.dto.PageResult;
import com.pigraising.envmonitor.dto.RealtimeMetric;
import com.pigraising.envmonitor.entity.EnvData;
import com.pigraising.envmonitor.entity.Threshold;
import com.pigraising.envmonitor.mapper.EnvDataMapper;
import com.pigraising.envmonitor.mapper.ThresholdMapper;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 环境数据查询：实时指标、最新记录、历史分页
 */
@Service
@RequiredArgsConstructor
public class EnvDataService {

    /** 实时页最新记录条数 */
    private static final int REALTIME_ROW_LIMIT = 10;

    /** 计算实时指标与趋势时回看的记录条数 */
    private static final int METRIC_LOOKBACK = 50;

    /** 分页时单页最大条数 */
    private static final long MAX_PAGE_SIZE = 200;

    /** 指标定义：接口字段、展示名、对应阈值指标名、默认单位与默认范围 */
    private static final List<MetricSpec> METRIC_SPECS = Arrays.asList(
            new MetricSpec("temperature", "舍内温度", "温度", "℃", 18.0, 28.0, EnvData::getTemperature),
            new MetricSpec("humidity", "舍内湿度", "湿度", "%", 40.0, 80.0, EnvData::getHumidity),
            new MetricSpec("ammonia", "氨气浓度", "氨气", "ppm", 0.0, 20.0, EnvData::getAmmonia),
            new MetricSpec("co2", "二氧化碳", "二氧化碳", "ppm", 300.0, 1500.0, row -> toDouble(row.getCo2())),
            new MetricSpec("light", "光照强度", "光照", "lx", 100.0, 600.0, row -> toDouble(row.getLight()))
    );

    private final EnvDataMapper envDataMapper;
    private final ThresholdMapper thresholdMapper;

    /**
     * 实时指标：取每种指标最近一次有值的记录，并与上一条同指标记录比较得出趋势
     */
    public List<RealtimeMetric> realtimeMetrics() {
        List<EnvData> recent = envDataMapper.selectPage(
                new Page<>(1, METRIC_LOOKBACK, false),
                Wrappers.<EnvData>lambdaQuery()
                        .orderByDesc(EnvData::getCollectTime)
                        .orderByDesc(EnvData::getId))
                .getRecords();

        Map<String, Threshold> thresholdMap = thresholdMapper.selectList(null).stream()
                .collect(Collectors.toMap(Threshold::getMetric, threshold -> threshold, (first, second) -> first));

        List<RealtimeMetric> metrics = new ArrayList<>(METRIC_SPECS.size());
        for (MetricSpec spec : METRIC_SPECS) {
            Double value = null;
            Double previous = null;
            for (EnvData row : recent) {
                Double current = spec.getExtractor().apply(row);
                if (current == null) {
                    continue;
                }
                if (value == null) {
                    value = current;
                } else {
                    previous = current;
                    break;
                }
            }

            Threshold threshold = thresholdMap.get(spec.getThresholdMetric());
            String unit = threshold != null && StringUtils.hasText(threshold.getUnit())
                    ? threshold.getUnit()
                    : spec.getUnit();
            Double min = threshold != null ? threshold.getMin() : spec.getDefaultMin();
            Double max = threshold != null ? threshold.getMax() : spec.getDefaultMax();

            metrics.add(new RealtimeMetric(spec.getKey(), spec.getLabel(), value, unit, min, max,
                    trendOf(value, previous)));
        }
        return metrics;
    }

    /**
     * 实时页最新上报记录，按采集时间倒序
     */
    public List<EnvData> realtimeRows() {
        return envDataMapper.selectPage(
                new Page<>(1, REALTIME_ROW_LIMIT, false),
                Wrappers.<EnvData>lambdaQuery()
                        .orderByDesc(EnvData::getCollectTime)
                        .orderByDesc(EnvData::getId))
                .getRecords();
    }

    /**
     * 历史数据分页查询
     */
    public PageResult<EnvData> history(String sensorCode, LocalDateTime beginTime, LocalDateTime endTime,
                                       long pageNum, long pageSize) {
        long current = pageNum < 1 ? 1 : pageNum;
        long size = pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);

        LambdaQueryWrapper<EnvData> wrapper = Wrappers.<EnvData>lambdaQuery()
                .eq(StringUtils.hasText(sensorCode), EnvData::getSensorCode, sensorCode)
                .ge(beginTime != null, EnvData::getCollectTime, beginTime)
                .le(endTime != null, EnvData::getCollectTime, endTime)
                .orderByDesc(EnvData::getCollectTime)
                .orderByDesc(EnvData::getId);

        Page<EnvData> page = envDataMapper.selectPage(new Page<>(current, size), wrapper);
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    /**
     * 趋势判断：与上一条记录相差不足 1% 视为平稳
     */
    private String trendOf(Double value, Double previous) {
        if (value == null || previous == null) {
            return "平稳";
        }
        double diff = value - previous;
        if (Math.abs(diff) < 1e-6) {
            return "平稳";
        }
        double base = Math.abs(previous) < 1e-6 ? 1.0 : Math.abs(previous);
        if (Math.abs(diff) / base < 0.01) {
            return "平稳";
        }
        return diff > 0 ? "上升" : "下降";
    }

    private static Double toDouble(Integer value) {
        return value == null ? null : value.doubleValue();
    }

    /**
     * 指标定义
     */
    @Getter
    @AllArgsConstructor
    private static class MetricSpec {

        private final String key;
        private final String label;
        private final String thresholdMetric;
        private final String unit;
        private final Double defaultMin;
        private final Double defaultMax;
        private final Function<EnvData, Double> extractor;
    }
}
