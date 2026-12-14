package com.smartfarm.warning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartfarm.warning.entity.AlarmRecord;
import com.smartfarm.warning.entity.WorkOrder;
import com.smartfarm.warning.mapper.AlarmRecordMapper;
import com.smartfarm.warning.mapper.WorkOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运行看板统计
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter LABEL_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");

    private final AlarmRecordMapper alarmMapper;
    private final WorkOrderMapper orderMapper;

    public Map<String, Object> overview() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        long todayAlarm = alarmMapper.selectCount(new LambdaQueryWrapper<AlarmRecord>()
                .ge(AlarmRecord::getAlarmTime, todayStart));
        long pendingAlarm = alarmMapper.selectCount(new LambdaQueryWrapper<AlarmRecord>()
                .in(AlarmRecord::getStatus, 0, 1));
        long seriousAlarm = alarmMapper.selectCount(new LambdaQueryWrapper<AlarmRecord>()
                .ge(AlarmRecord::getAlarmLevel, 3)
                .in(AlarmRecord::getStatus, 0, 1));
        long waitAssign = orderMapper.selectCount(new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getStatus, 0));
        long processing = orderMapper.selectCount(new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getStatus, 1));
        long waitAccept = orderMapper.selectCount(new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getStatus, 2));
        long totalOrder = orderMapper.selectCount(null);
        long closedOrder = orderMapper.selectCount(new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getStatus, 3));
        double closeRate = totalOrder == 0 ? 0
                : Math.round(closedOrder * 10000.0 / totalOrder) / 100.0;

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("todayAlarm", todayAlarm);
        map.put("pendingAlarm", pendingAlarm);
        map.put("seriousAlarm", seriousAlarm);
        map.put("waitAssign", waitAssign);
        map.put("processing", processing);
        map.put("waitAccept", waitAccept);
        map.put("totalOrder", totalOrder);
        map.put("closedOrder", closedOrder);
        map.put("closeRate", closeRate);
        return map;
    }

    /**
     * 近 7 天告警趋势，自动补齐没有告警的日期
     */
    public List<Map<String, Object>> alarmTrend(int days) {
        int range = Math.min(Math.max(days, 1), 30);
        List<Map<String, Object>> rows = alarmMapper.selectTrend(range - 1);
        Map<String, Map<String, Object>> byDay = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            byDay.put(String.valueOf(row.get("day")), row);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = range - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            String key = date.format(DAY_FORMATTER);
            Map<String, Object> row = byDay.get(key);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("day", date.format(LABEL_FORMATTER));
            item.put("total", row == null ? 0 : toLong(row.get("total")));
            item.put("serious", row == null ? 0 : toLong(row.get("serious")));
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> levelDistribution(int days) {
        int range = Math.min(Math.max(days, 1), 30);
        Map<Integer, Long> data = new LinkedHashMap<>();
        for (Map<String, Object> row : alarmMapper.selectLevelDistribution(range - 1)) {
            data.put(toInt(row.get("level")), toLong(row.get("total")));
        }
        String[] names = {"一般", "较重", "严重", "紧急"};
        List<Map<String, Object>> result = new ArrayList<>();
        for (int level = 1; level <= 4; level++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("level", level);
            item.put("name", names[level - 1]);
            item.put("value", data.getOrDefault(level, 0L));
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> orderStatus() {
        Map<Integer, Long> counts = new LinkedHashMap<>();
        for (WorkOrder order : orderMapper.selectList(null)) {
            counts.merge(order.getStatus(), 1L, Long::sum);
        }
        String[] names = {"待分派", "处理中", "待验收", "已关闭"};
        List<Map<String, Object>> result = new ArrayList<>();
        for (int status = 0; status <= 3; status++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("status", status);
            item.put("name", names[status]);
            item.put("value", counts.getOrDefault(status, 0L));
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> barnRanking(int days) {
        int range = Math.min(Math.max(days, 1), 30);
        return alarmMapper.selectBarnRanking(range - 1);
    }

    public Map<String, Object> recent() {
        List<AlarmRecord> alarms = alarmMapper.selectList(new LambdaQueryWrapper<AlarmRecord>()
                .orderByDesc(AlarmRecord::getAlarmTime)
                .last("limit 5"));
        List<WorkOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<WorkOrder>()
                .in(WorkOrder::getStatus, 0, 1, 2)
                .orderByDesc(WorkOrder::getCreateTime)
                .last("limit 5"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("alarms", alarms);
        result.put("orders", orders);
        return result;
    }

    private long toLong(Object value) {
        return value == null ? 0 : Long.parseLong(value.toString());
    }

    private int toInt(Object value) {
        return value == null ? 0 : Integer.parseInt(value.toString());
    }
}
