package com.livestock.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.livestock.entity.*;
import com.livestock.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HealthService {

    private final BarnMapper barnMapper;
    private final ZoneMapper zoneMapper;
    private final LivestockMapper livestockMapper;
    private final FeedingRecordMapper feedingRecordMapper;
    private final WaterRecordMapper waterRecordMapper;
    private final WaterAlertMapper waterAlertMapper;
    private final DiseaseReportMapper diseaseMapper;
    private final FeedingService feedingService;

    private static final DateTimeFormatter MM_DD = DateTimeFormatter.ofPattern("MM-dd");

    /**
     * 养殖健康看板：聚合存栏、采食、饮水、疫病与告警数据
     */
    public Map<String, Object> overview(int days, String category) {
        int span = days <= 0 ? 7 : days;
        LocalDate today = LocalDate.now();
        LocalDateTime start = today.minusDays(span - 1L).atStartOfDay();

        boolean filterCat = StringUtils.hasText(category);
        List<Barn> barns = barnMapper.selectList(new LambdaQueryWrapper<Barn>()
                .eq(filterCat, Barn::getCategory, category));
        Set<Long> barnIds = barns.stream().map(Barn::getId).collect(Collectors.toSet());
        List<Zone> zones = zoneMapper.selectList(new LambdaQueryWrapper<Zone>()
                .in(filterCat && !barnIds.isEmpty(), Zone::getBarnId, barnIds));
        Set<Long> zoneIds = zones.stream().map(Zone::getId).collect(Collectors.toSet());

        List<Livestock> livestockList = livestockMapper.selectList(new LambdaQueryWrapper<Livestock>()
                .eq(Livestock::getStatus, "ACTIVE")
                .eq(filterCat, Livestock::getCategory, category));
        List<FeedingRecord> feedRecords = feedingRecordMapper.selectList(new LambdaQueryWrapper<FeedingRecord>()
                .ge(FeedingRecord::getFeedTime, start)
                .in(filterCat && !zoneIds.isEmpty(), FeedingRecord::getZoneId, zoneIds));
        List<WaterRecord> waterRecords = waterRecordMapper.selectList(new LambdaQueryWrapper<WaterRecord>()
                .ge(WaterRecord::getRecordTime, start)
                .in(filterCat && !barnIds.isEmpty(), WaterRecord::getBarnId, barnIds));
        List<WaterAlert> alerts = waterAlertMapper.selectList(new LambdaQueryWrapper<WaterAlert>()
                .ge(WaterAlert::getAlertTime, start)
                .in(filterCat && !barnIds.isEmpty(), WaterAlert::getBarnId, barnIds));
        List<DiseaseReport> diseases = diseaseMapper.selectList(new LambdaQueryWrapper<DiseaseReport>()
                .ge(DiseaseReport::getReportTime, start)
                .in(filterCat && !zoneIds.isEmpty(), DiseaseReport::getZoneId, zoneIds));

        Long pendingAlerts = waterAlertMapper.selectCount(new LambdaQueryWrapper<WaterAlert>()
                .eq(WaterAlert::getStatus, "UNHANDLED")
                .in(filterCat && !barnIds.isEmpty(), WaterAlert::getBarnId, barnIds));
        Long pendingDiseases = diseaseMapper.selectCount(new LambdaQueryWrapper<DiseaseReport>()
                .eq(DiseaseReport::getStatus, "PENDING")
                .in(filterCat && !zoneIds.isEmpty(), DiseaseReport::getZoneId, zoneIds));

        LocalDateTime todayStart = today.atStartOfDay();
        double todayFeed = feedRecords.stream()
                .filter(r -> !r.getFeedTime().isBefore(todayStart))
                .mapToDouble(r -> r.getFeedAmount() == null ? 0 : r.getFeedAmount().doubleValue())
                .sum();
        double todayWaterAvg = waterRecords.stream()
                .filter(r -> !r.getRecordTime().isBefore(todayStart))
                .filter(r -> r.getFlow() != null)
                .mapToDouble(r -> r.getFlow().doubleValue())
                .average().orElse(0);
        long todayWarnings = waterRecords.stream()
                .filter(r -> !r.getRecordTime().isBefore(todayStart))
                .filter(r -> r.getWarningFlag() != null && r.getWarningFlag() == 1)
                .count();

        int feedingAnomalies = feedingService.countAnomaly();
        int healthScore = 100 - pendingAlerts.intValue() * 6 - pendingDiseases.intValue() * 8
                - (int) todayWarnings * 2 - feedingAnomalies * 5;
        healthScore = Math.max(50, Math.min(100, healthScore));

        // 按日聚合趋势
        Map<LocalDate, Double> feedMap = feedRecords.stream()
                .collect(Collectors.groupingBy(r -> r.getFeedTime().toLocalDate(),
                        Collectors.summingDouble(r -> r.getFeedAmount() == null ? 0 : r.getFeedAmount().doubleValue())));
        Map<LocalDate, Double> waterMap = waterRecords.stream()
                .filter(r -> r.getFlow() != null)
                .collect(Collectors.groupingBy(r -> r.getRecordTime().toLocalDate(),
                        Collectors.averagingDouble(r -> r.getFlow().doubleValue())));
        Map<LocalDate, Long> alertMap = alerts.stream()
                .filter(a -> a.getAlertTime() != null)
                .collect(Collectors.groupingBy(a -> a.getAlertTime().toLocalDate(), Collectors.counting()));
        Map<LocalDate, Long> diseaseMap = diseases.stream()
                .filter(d -> d.getReportTime() != null)
                .collect(Collectors.groupingBy(d -> d.getReportTime().toLocalDate(), Collectors.counting()));

        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 0; i < span; i++) {
            LocalDate day = today.minusDays(span - 1L - i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", day.format(MM_DD));
            item.put("feedAmount", round(feedMap.getOrDefault(day, 0D)));
            item.put("waterFlow", round(waterMap.getOrDefault(day, 0D)));
            item.put("alertCount", alertMap.getOrDefault(day, 0L));
            item.put("diseaseCount", diseaseMap.getOrDefault(day, 0L));
            trend.add(item);
        }

        // 存栏分布：全部时按三大品类对比（畜禽/水产/设施），指定品类时按该品类下的品种对比
        Map<String, String> catName = new HashMap<>();
        catName.put("LIVESTOCK", "畜禽养殖");
        catName.put("AQUATIC", "水产养殖");
        catName.put("GREENHOUSE", "设施种植");
        Map<String, Long> breedMap;
        if (filterCat) {
            breedMap = livestockList.stream()
                    .collect(Collectors.groupingBy(l -> l.getVariety() == null || l.getVariety().isEmpty() ? "未知" : l.getVariety(),
                            Collectors.counting()));
        } else {
            breedMap = livestockList.stream()
                    .collect(Collectors.groupingBy(
                            l -> catName.getOrDefault(l.getCategory(),
                                    l.getCategory() == null || l.getCategory().isEmpty() ? "未知" : l.getCategory()),
                            Collectors.counting()));
        }
        // 固定展示顺序：畜禽 → 水产 → 设施
        List<String> order = filterCat
                ? new ArrayList<>(breedMap.keySet())
                : Arrays.asList("畜禽养殖", "水产养殖", "设施种植");
        List<Map<String, Object>> breedDistribution = new ArrayList<>();
        for (String name : order) {
            Long value = breedMap.get(name);
            if (value == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", name);
            item.put("value", value);
            breedDistribution.add(item);
        }

        // 分区存栏
        Map<Long, String> barnNames = barns.stream()
                .collect(Collectors.toMap(Barn::getId, Barn::getName, (a, b) -> a));
        List<Map<String, Object>> zoneStock = new ArrayList<>();
        for (Zone zone : zones) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", barnNames.getOrDefault(zone.getBarnId(), "") + "-" + zone.getZoneNo());
            item.put("value", zone.getCurrentStock() == null ? 0 : zone.getCurrentStock());
            item.put("capacity", zone.getCapacity() == null ? 0 : zone.getCapacity());
            zoneStock.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("barnCount", barns.size());
        result.put("zoneCount", zones.size());
        result.put("livestockCount", livestockList.size());
        result.put("todayFeed", round(todayFeed));
        result.put("todayWaterAvg", round(todayWaterAvg));
        result.put("pendingAlerts", pendingAlerts);
        result.put("pendingDiseases", pendingDiseases);
        result.put("feedingAnomalies", feedingAnomalies);
        result.put("healthScore", healthScore);
        result.put("trend", trend);
        result.put("breedDistribution", breedDistribution);
        result.put("zoneStock", zoneStock);
        return result;
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
