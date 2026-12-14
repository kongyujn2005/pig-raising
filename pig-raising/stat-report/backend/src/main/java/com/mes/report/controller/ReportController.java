package com.mes.report.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mes.basic.entity.Device;
import com.mes.basic.entity.Material;
import com.mes.basic.entity.Workshop;
import com.mes.basic.mapper.DeviceMapper;
import com.mes.basic.mapper.MaterialMapper;
import com.mes.basic.mapper.WorkshopMapper;
import com.mes.common.Result;
import com.mes.device.entity.DeviceAlarm;
import com.mes.device.entity.DeviceTelemetry;
import com.mes.device.mapper.DeviceAlarmMapper;
import com.mes.device.mapper.DeviceTelemetryMapper;
import com.mes.quality.entity.Defect;
import com.mes.quality.entity.Inspection;
import com.mes.quality.mapper.DefectMapper;
import com.mes.quality.mapper.InspectionMapper;
import com.mes.stock.mapper.InventoryMapper;
import com.mes.work.entity.WorkOrder;
import com.mes.work.entity.WorkReport;
import com.mes.work.mapper.WorkOrderMapper;
import com.mes.work.mapper.WorkReportMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 统计报表：产量、质量、设备利用率
 */
@RestController
@RequestMapping("/report")
public class ReportController {

    private final WorkReportMapper reportMapper;
    private final WorkOrderMapper workOrderMapper;
    private final InspectionMapper inspectionMapper;
    private final DefectMapper defectMapper;
    private final DeviceTelemetryMapper telemetryMapper;
    private final DeviceAlarmMapper alarmMapper;
    private final DeviceMapper deviceMapper;
    private final WorkshopMapper workshopMapper;
    private final InventoryMapper inventoryMapper;
    private final MaterialMapper materialMapper;

    public ReportController(WorkReportMapper reportMapper, WorkOrderMapper workOrderMapper,
                            InspectionMapper inspectionMapper, DefectMapper defectMapper,
                            DeviceTelemetryMapper telemetryMapper, DeviceAlarmMapper alarmMapper,
                            DeviceMapper deviceMapper, WorkshopMapper workshopMapper,
                            InventoryMapper inventoryMapper, MaterialMapper materialMapper) {
        this.reportMapper = reportMapper;
        this.workOrderMapper = workOrderMapper;
        this.inspectionMapper = inspectionMapper;
        this.defectMapper = defectMapper;
        this.telemetryMapper = telemetryMapper;
        this.alarmMapper = alarmMapper;
        this.deviceMapper = deviceMapper;
        this.workshopMapper = workshopMapper;
        this.inventoryMapper = inventoryMapper;
        this.materialMapper = materialMapper;
    }

    /** 产量统计：按日 / 按车间 */
    @GetMapping("/output")
    public Result<Map<String, Object>> output(@RequestParam(required = false) String start,
                                              @RequestParam(required = false) String end,
                                              @RequestParam(defaultValue = "day") String groupBy) {
        LocalDate[] range = parseRange(start, end);
        List<WorkReport> reports = reportMapper.selectList(new QueryWrapper<WorkReport>()
                .ge("report_time", range[0].atStartOfDay())
                .lt("report_time", range[1].plusDays(1).atStartOfDay()));
        Map<Long, WorkOrder> orders = workOrderMapper.selectList(null).stream()
                .collect(Collectors.toMap(WorkOrder::getId, o -> o, (a, b) -> a));
        Map<Long, String> workshopNames = workshopMapper.selectList(null).stream()
                .collect(Collectors.toMap(Workshop::getId, Workshop::getName, (a, b) -> a));

        List<Map<String, Object>> rows = new ArrayList<>();
        if ("workshop".equalsIgnoreCase(groupBy)) {
            Map<String, int[]> stats = new HashMap<>();
            for (WorkReport report : reports) {
                WorkOrder order = orders.get(report.getWorkOrderId());
                String name = "未分配车间";
                if (order != null && order.getWorkshopId() != null) {
                    name = workshopNames.getOrDefault(order.getWorkshopId(), "未分配车间");
                }
                int[] value = stats.computeIfAbsent(name, k -> new int[4]);
                value[0] += nvl(report.getReportQty());
                value[1] += nvl(report.getGoodQty());
                value[2] += nvl(report.getBadQty());
                value[3] += 1;
            }
            stats.forEach((name, value) -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("name", name);
                row.put("total", value[0]);
                row.put("good", value[1]);
                row.put("bad", value[2]);
                row.put("times", value[3]);
                rows.add(row);
            });
            rows.sort((a, b) -> Integer.compare((Integer) b.get("total"), (Integer) a.get("total")));
        } else {
            Map<LocalDate, int[]> stats = new LinkedHashMap<>();
            for (LocalDate date = range[0]; !date.isAfter(range[1]); date = date.plusDays(1)) {
                stats.put(date, new int[3]);
            }
            for (WorkReport report : reports) {
                LocalDate date = report.getReportTime().toLocalDate();
                int[] value = stats.get(date);
                if (value == null) {
                    continue;
                }
                value[0] += nvl(report.getReportQty());
                value[1] += nvl(report.getGoodQty());
                value[2] += nvl(report.getBadQty());
            }
            stats.forEach((date, value) -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("name", date.toString());
                row.put("total", value[0]);
                row.put("good", value[1]);
                row.put("bad", value[2]);
                rows.add(row);
            });
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("rows", rows);
        data.put("start", range[0].toString());
        data.put("end", range[1].toString());
        int total = rows.stream().mapToInt(r -> (Integer) r.get("total")).sum();
        int good = rows.stream().mapToInt(r -> (Integer) r.get("good")).sum();
        int bad = rows.stream().mapToInt(r -> (Integer) r.get("bad")).sum();
        data.put("totalQty", total);
        data.put("goodQty", good);
        data.put("badQty", bad);
        data.put("passRate", total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(good).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP));
        return Result.ok(data);
    }

    /** 质量报表：检验量、合格率与缺陷类型分布 */
    @GetMapping("/quality")
    public Result<Map<String, Object>> quality(@RequestParam(required = false) String start,
                                               @RequestParam(required = false) String end) {
        LocalDate[] range = parseRange(start, end);
        List<Inspection> inspections = inspectionMapper.selectList(new QueryWrapper<Inspection>()
                .ge("inspect_time", range[0].atStartOfDay())
                .lt("inspect_time", range[1].plusDays(1).atStartOfDay()));
        List<Long> ids = inspections.stream().map(Inspection::getId).collect(Collectors.toList());
        List<Defect> defects = ids.isEmpty() ? Collections.<Defect>emptyList()
                : defectMapper.selectList(new QueryWrapper<Defect>().in("inspection_id", ids));

        Map<String, Integer> typeCount = new LinkedHashMap<>();
        for (Defect defect : defects) {
            typeCount.merge(defect.getDefectType() == null ? "未分类" : defect.getDefectType(),
                    nvl(defect.getQty()), Integer::sum);
        }
        List<Map<String, Object>> defectRows = new ArrayList<>();
        typeCount.forEach((type, qty) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", type);
            row.put("qty", qty);
            defectRows.add(row);
        });
        defectRows.sort((a, b) -> Integer.compare((Integer) b.get("qty"), (Integer) a.get("qty")));

        int inspectQty = inspections.stream().mapToInt(i -> nvl(i.getInspectQty())).sum();
        int qualifiedQty = inspections.stream().mapToInt(i -> nvl(i.getQualifiedQty())).sum();
        int defectQty = inspections.stream().mapToInt(i -> nvl(i.getDefectQty())).sum();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("inspectCount", inspections.size());
        data.put("inspectQty", inspectQty);
        data.put("qualifiedQty", qualifiedQty);
        data.put("defectQty", defectQty);
        data.put("passRate", inspectQty == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(qualifiedQty).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(inspectQty), 2, RoundingMode.HALF_UP));
        data.put("defectTypes", defectRows);
        data.put("inspections", inspections);
        return Result.ok(data);
    }

    /** 设备报表：产量、报警次数与运行率 */
    @GetMapping("/device")
    public Result<List<Map<String, Object>>> device(@RequestParam(required = false) String start,
                                                    @RequestParam(required = false) String end) {
        LocalDate[] range = parseRange(start, end);
        LocalDateTime from = range[0].atStartOfDay();
        LocalDateTime to = range[1].plusDays(1).atStartOfDay();
        List<DeviceTelemetry> telemetry = telemetryMapper.selectList(new QueryWrapper<DeviceTelemetry>()
                .ge("collect_time", from).lt("collect_time", to));
        List<DeviceAlarm> alarms = alarmMapper.selectList(new QueryWrapper<DeviceAlarm>()
                .ge("alarm_time", from).lt("alarm_time", to));

        Map<Long, int[]> stat = new HashMap<>();
        for (DeviceTelemetry item : telemetry) {
            int[] value = stat.computeIfAbsent(item.getDeviceId(), k -> new int[4]);
            value[0] += nvl(item.getOutputCount());
            value[1] += 1;
            if ("RUNNING".equals(item.getStatus())) {
                value[2] += 1;
            }
        }
        for (DeviceAlarm alarm : alarms) {
            int[] value = stat.computeIfAbsent(alarm.getDeviceId(), k -> new int[4]);
            value[3] += 1;
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Device device : deviceMapper.selectList(null)) {
            int[] value = stat.getOrDefault(device.getId(), new int[4]);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("deviceId", device.getId());
            row.put("deviceCode", device.getCode());
            row.put("deviceName", device.getName());
            row.put("devType", device.getDevType());
            row.put("outputCount", value[0]);
            row.put("sampleCount", value[1]);
            row.put("runRate", value[1] == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(value[2]).multiply(BigDecimal.valueOf(100))
                            .divide(BigDecimal.valueOf(value[1]), 2, RoundingMode.HALF_UP));
            row.put("alarmCount", value[3]);
            rows.add(row);
        }
        rows.sort((a, b) -> Integer.compare((Integer) b.get("outputCount"), (Integer) a.get("outputCount")));
        return Result.ok(rows);
    }

    /** 库存金额汇总 */
    @GetMapping("/stock-value")
    public Result<Map<String, Object>> stockValue() {
        Map<Long, BigDecimal> prices = materialMapper.selectList(null).stream()
                .collect(Collectors.toMap(Material::getId,
                        m -> m.getPrice() == null ? BigDecimal.ZERO : m.getPrice(), (a, b) -> a));
        BigDecimal totalQty = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (com.mes.stock.entity.Inventory inv : inventoryMapper.selectList(null)) {
            int qty = inv.getQty() == null ? 0 : inv.getQty();
            totalQty = totalQty.add(BigDecimal.valueOf(qty));
            BigDecimal price = prices.getOrDefault(inv.getMaterialId(), BigDecimal.ZERO);
            totalAmount = totalAmount.add(price.multiply(BigDecimal.valueOf(qty)));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalQty", totalQty);
        data.put("totalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
        return Result.ok(data);
    }

    private LocalDate[] parseRange(String start, String end) {
        LocalDate endDate = end == null || end.isEmpty() ? LocalDate.now() : LocalDate.parse(end);
        LocalDate startDate = start == null || start.isEmpty() ? endDate.minusDays(6) : LocalDate.parse(start);
        if (startDate.isAfter(endDate)) {
            LocalDate temp = startDate;
            startDate = endDate;
            endDate = temp;
        }
        return new LocalDate[]{startDate, endDate};
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
