package com.pigraising.statreport.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.pigraising.statreport.entity.EnergyDaily;
import com.pigraising.statreport.mapper.EnergyDailyMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 能耗统计服务：按分类与时间范围汇总分项能耗、用水与折算费用。
 */
@Service
public class EnergyDailyService {

    private final EnergyDailyMapper energyDailyMapper;

    public EnergyDailyService(EnergyDailyMapper energyDailyMapper) {
        this.energyDailyMapper = energyDailyMapper;
    }

    /** 最近 days 天的能耗明细，可按分类过滤 */
    public List<EnergyDaily> recent(int days, String category) {
        LocalDate from = LocalDate.now().minusDays(Math.max(days, 1) - 1L);
        QueryWrapper<EnergyDaily> wrapper = new QueryWrapper<>();
        wrapper.ge("stat_date", from);
        if (category != null && !category.trim().isEmpty()) {
            wrapper.eq("category", category.trim());
        }
        wrapper.orderByAsc("stat_date").orderByAsc("unit_code");
        return energyDailyMapper.selectList(wrapper);
    }

    /** 最近 days 天的汇总（总用电、总用水、总费用、分项合计） */
    public Map<String, Object> summary(int days, String category) {
        List<EnergyDaily> rows = recent(days, category);
        BigDecimal electric = BigDecimal.ZERO;
        BigDecimal water = BigDecimal.ZERO;
        BigDecimal cost = BigDecimal.ZERO;
        BigDecimal item1 = BigDecimal.ZERO;
        BigDecimal item2 = BigDecimal.ZERO;
        BigDecimal item3 = BigDecimal.ZERO;
        BigDecimal item4 = BigDecimal.ZERO;
        for (EnergyDaily row : rows) {
            electric = electric.add(nvl(row.getElectricKwh()));
            water = water.add(nvl(row.getWaterM3()));
            cost = cost.add(nvl(row.getCostYuan()));
            item1 = item1.add(nvl(row.getItem1()));
            item2 = item2.add(nvl(row.getItem2()));
            item3 = item3.add(nvl(row.getItem3()));
            item4 = item4.add(nvl(row.getItem4()));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("days", days);
        result.put("category", category == null ? "" : category);
        result.put("recordCount", rows.size());
        result.put("electricKwh", electric);
        result.put("waterM3", water);
        result.put("costYuan", cost);
        result.put("item1", item1);
        result.put("item2", item2);
        result.put("item3", item3);
        result.put("item4", item4);
        return result;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
