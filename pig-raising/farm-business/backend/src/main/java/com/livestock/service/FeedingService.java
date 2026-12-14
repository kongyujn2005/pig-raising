package com.livestock.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.livestock.common.BusinessException;
import com.livestock.entity.FeedingPlan;
import com.livestock.entity.FeedingRecord;
import com.livestock.entity.Zone;
import com.livestock.mapper.FeedingPlanMapper;
import com.livestock.mapper.FeedingRecordMapper;
import com.livestock.mapper.ZoneMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FeedingService {

    private final FeedingPlanMapper planMapper;
    private final FeedingRecordMapper recordMapper;
    private final ZoneMapper zoneMapper;

    public Page<FeedingPlan> planPage(long current, long size, Long zoneId, String status, String keyword) {
        LambdaQueryWrapper<FeedingPlan> wrapper = new LambdaQueryWrapper<>();
        if (zoneId != null) {
            wrapper.eq(FeedingPlan::getZoneId, zoneId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(FeedingPlan::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(FeedingPlan::getPlanNo, keyword)
                    .or().like(FeedingPlan::getBatchNo, keyword)
                    .or().like(FeedingPlan::getFeedName, keyword));
        }
        wrapper.orderByDesc(FeedingPlan::getFeedTime);
        return planMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public void createPlan(FeedingPlan plan) {
        plan.setPlanNo("FP-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
        plan.setStatus("PENDING");
        if (plan.getFeedTime() == null) {
            plan.setFeedTime(LocalDateTime.now());
        }
        planMapper.insert(plan);
    }

    public void updatePlan(FeedingPlan plan) {
        if (plan.getId() == null || planMapper.selectById(plan.getId()) == null) {
            throw new BusinessException("饲喂计划不存在");
        }
        plan.setPlanNo(null);
        planMapper.updateById(plan);
    }

    public void deletePlan(Long id) {
        planMapper.deleteById(id);
    }

    /**
     * 执行饲喂计划，生成实际饲喂记录
     */
    public FeedingRecord executePlan(Long id, String operator) {
        FeedingPlan plan = planMapper.selectById(id);
        if (plan == null) {
            throw new BusinessException("饲喂计划不存在");
        }
        if ("EXECUTED".equals(plan.getStatus())) {
            throw new BusinessException("该计划已执行");
        }
        FeedingRecord record = new FeedingRecord();
        record.setPlanId(plan.getId());
        record.setZoneId(plan.getZoneId());
        record.setBatchNo(plan.getBatchNo());
        record.setFeedName(plan.getFeedName());
        record.setFeedAmount(plan.getFeedAmount());
        record.setFeedTime(LocalDateTime.now());
        record.setSource("MANUAL");
        record.setOperator(StringUtils.hasText(operator) ? operator : "管理员");
        recordMapper.insert(record);

        plan.setStatus("EXECUTED");
        planMapper.updateById(plan);
        return record;
    }

    public Page<FeedingRecord> recordPage(long current, long size, Long zoneId,
                                          LocalDateTime start, LocalDateTime end, String source) {
        LambdaQueryWrapper<FeedingRecord> wrapper = new LambdaQueryWrapper<>();
        if (zoneId != null) {
            wrapper.eq(FeedingRecord::getZoneId, zoneId);
        }
        if (start != null) {
            wrapper.ge(FeedingRecord::getFeedTime, start);
        }
        if (end != null) {
            wrapper.le(FeedingRecord::getFeedTime, end);
        }
        if (StringUtils.hasText(source)) {
            wrapper.eq(FeedingRecord::getSource, source);
        }
        wrapper.orderByDesc(FeedingRecord::getFeedTime);
        return recordMapper.selectPage(new Page<>(current, size), wrapper);
    }

    /**
     * 新增实际饲喂记录：人工录入或自动饲喂设备上报
     */
    public FeedingRecord createRecord(FeedingRecord record) {
        if (record.getFeedTime() == null) {
            record.setFeedTime(LocalDateTime.now());
        }
        if (!StringUtils.hasText(record.getSource())) {
            record.setSource("MANUAL");
        }
        recordMapper.insert(record);
        return record;
    }

    public void deleteRecord(Long id) {
        recordMapper.deleteById(id);
    }

    /**
     * 最近 N 天饲喂量统计
     */
    public List<Map<String, Object>> stats(int days) {
        LocalDate start = LocalDate.now().minusDays(days - 1L);
        List<FeedingRecord> records = recordMapper.selectList(new LambdaQueryWrapper<FeedingRecord>()
                .ge(FeedingRecord::getFeedTime, start.atStartOfDay()));
        Map<LocalDate, BigDecimal> amountMap = new LinkedHashMap<>();
        for (int i = 0; i < days; i++) {
            amountMap.put(start.plusDays(i), BigDecimal.ZERO);
        }
        for (FeedingRecord r : records) {
            LocalDate day = r.getFeedTime().toLocalDate();
            BigDecimal amount = r.getFeedAmount() == null ? BigDecimal.ZERO : r.getFeedAmount();
            amountMap.merge(day, amount, BigDecimal::add);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        amountMap.forEach((day, amount) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", day.format(DateTimeFormatter.ofPattern("MM-dd")));
            item.put("amount", amount);
            result.add(item);
        });
        return result;
    }

    /**
     * 采食异常检测：最近一次投喂量较近 7 天均值降幅超过 50% 的分区
     */
    public List<Map<String, Object>> anomaly() {
        LocalDateTime start = LocalDateTime.now().minusDays(7);
        List<FeedingRecord> records = recordMapper.selectList(new LambdaQueryWrapper<FeedingRecord>()
                .ge(FeedingRecord::getFeedTime, start)
                .orderByDesc(FeedingRecord::getFeedTime));
        Map<Long, List<FeedingRecord>> grouped = records.stream()
                .filter(r -> r.getZoneId() != null)
                .collect(Collectors.groupingBy(FeedingRecord::getZoneId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Long, List<FeedingRecord>> entry : grouped.entrySet()) {
            List<FeedingRecord> list = entry.getValue();
            if (list.size() < 2) {
                continue;
            }
            BigDecimal latest = list.get(0).getFeedAmount() == null ? BigDecimal.ZERO : list.get(0).getFeedAmount();
            BigDecimal sum = BigDecimal.ZERO;
            for (FeedingRecord r : list) {
                sum = sum.add(r.getFeedAmount() == null ? BigDecimal.ZERO : r.getFeedAmount());
            }
            BigDecimal avg = sum.divide(BigDecimal.valueOf(list.size()), 2, RoundingMode.HALF_UP);
            if (avg.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal dropPct = BigDecimal.ONE.subtract(latest.divide(avg, 4, RoundingMode.HALF_UP))
                    .multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP);
            if (dropPct.compareTo(BigDecimal.valueOf(50)) > 0) {
                Zone zone = zoneMapper.selectById(entry.getKey());
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("zoneId", entry.getKey());
                item.put("zoneNo", zone != null ? zone.getZoneNo() : null);
                item.put("location", zone != null ? zone.getLocation() : null);
                item.put("latestAmount", latest);
                item.put("avgAmount", avg);
                item.put("dropPct", dropPct);
                item.put("latestTime", list.get(0).getFeedTime());
                result.add(item);
            }
        }
        result.sort((a, b) -> ((BigDecimal) b.get("dropPct")).compareTo((BigDecimal) a.get("dropPct")));
        return result;
    }

    /**
     * 采食异常分区数量（供健康评分联动使用）
     */
    public int countAnomaly() {
        return anomaly().size();
    }
}
