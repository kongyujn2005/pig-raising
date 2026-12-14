package com.mes.report.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mes.basic.entity.Device;
import com.mes.basic.entity.Material;
import com.mes.basic.entity.Process;
import com.mes.basic.entity.Workshop;
import com.mes.basic.mapper.DeviceMapper;
import com.mes.basic.mapper.MaterialMapper;
import com.mes.basic.mapper.ProcessMapper;
import com.mes.basic.mapper.WorkshopMapper;
import com.mes.common.Result;
import com.mes.device.entity.DeviceAlarm;
import com.mes.device.mapper.DeviceAlarmMapper;
import com.mes.order.entity.SalesOrder;
import com.mes.order.mapper.SalesOrderMapper;
import com.mes.quality.entity.Inspection;
import com.mes.quality.mapper.InspectionMapper;
import com.mes.stock.service.StockService;
import com.mes.work.entity.WorkOrder;
import com.mes.work.entity.WorkOrderTask;
import com.mes.work.entity.WorkReport;
import com.mes.work.mapper.WorkOrderMapper;
import com.mes.work.mapper.WorkOrderTaskMapper;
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 生产进度监控看板
 */
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final WorkOrderMapper workOrderMapper;
    private final WorkReportMapper reportMapper;
    private final InspectionMapper inspectionMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceAlarmMapper alarmMapper;
    private final SalesOrderMapper salesOrderMapper;
    private final ProcessMapper processMapper;
    private final MaterialMapper materialMapper;
    private final WorkshopMapper workshopMapper;
    private final WorkOrderTaskMapper taskMapper;
    private final StockService stockService;

    public DashboardController(WorkOrderMapper workOrderMapper, WorkReportMapper reportMapper,
                               InspectionMapper inspectionMapper, DeviceMapper deviceMapper,
                               DeviceAlarmMapper alarmMapper, SalesOrderMapper salesOrderMapper,
                               ProcessMapper processMapper, MaterialMapper materialMapper,
                               WorkshopMapper workshopMapper, WorkOrderTaskMapper taskMapper,
                               StockService stockService) {
        this.workOrderMapper = workOrderMapper;
        this.reportMapper = reportMapper;
        this.inspectionMapper = inspectionMapper;
        this.deviceMapper = deviceMapper;
        this.alarmMapper = alarmMapper;
        this.salesOrderMapper = salesOrderMapper;
        this.processMapper = processMapper;
        this.materialMapper = materialMapper;
        this.workshopMapper = workshopMapper;
        this.taskMapper = taskMapper;
        this.stockService = stockService;
    }

    /** 看板顶部核心指标 */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime tomorrowStart = todayStart.plusDays(1);

        List<WorkReport> todayReports = reportMapper.selectList(new QueryWrapper<WorkReport>()
                .ge("report_time", todayStart).lt("report_time", tomorrowStart));
        int todayTotal = todayReports.stream().mapToInt(r -> nvl(r.getReportQty())).sum();
        int todayGood = todayReports.stream().mapToInt(r -> nvl(r.getGoodQty())).sum();
        int todayBad = todayReports.stream().mapToInt(r -> nvl(r.getBadQty())).sum();

        long activeOrders = workOrderMapper.selectCount(new QueryWrapper<WorkOrder>()
                .in("status", "RELEASED", "RUNNING"));
        long draftOrders = workOrderMapper.selectCount(new QueryWrapper<WorkOrder>().eq("status", "DRAFT"));
        long completedOrders = workOrderMapper.selectCount(new QueryWrapper<WorkOrder>()
                .in("status", "COMPLETED", "CLOSED"));

        List<WorkOrder> running = workOrderMapper.selectList(new QueryWrapper<WorkOrder>()
                .in("status", "RELEASED", "RUNNING", "DRAFT"));
        int planQty = running.stream().mapToInt(o -> nvl(o.getPlanQty())).sum();
        int doneQty = running.stream().mapToInt(o -> nvl(o.getDoneQty())).sum();

        List<Device> devices = deviceMapper.selectList(null);
        long runningDevices = devices.stream().filter(d -> "RUNNING".equals(d.getStatus())).count();
        long faultDevices = devices.stream().filter(d -> "FAULT".equals(d.getStatus())).count();

        List<Inspection> inspections = inspectionMapper.selectList(new QueryWrapper<Inspection>()
                .ge("inspect_time", todayStart.minusDays(30)));
        int inspectQty = inspections.stream().mapToInt(i -> nvl(i.getInspectQty())).sum();
        int defectQty = inspections.stream().mapToInt(i -> nvl(i.getDefectQty())).sum();
        BigDecimal passRate = inspectQty == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(inspectQty - defectQty)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(inspectQty), 2, RoundingMode.HALF_UP);

        long unhandledAlarms = alarmMapper.selectCount(new QueryWrapper<DeviceAlarm>().eq("handled", 0));
        List<Map<String, Object>> stockAlerts = stockService.materialAlerts();
        long openSalesOrders = salesOrderMapper.selectCount(new QueryWrapper<SalesOrder>()
                .in("status", "NEW", "PRODUCING"));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("todayTotal", todayTotal);
        data.put("todayGood", todayGood);
        data.put("todayBad", todayBad);
        data.put("todayPassRate", todayTotal == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(todayGood).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(todayTotal), 2, RoundingMode.HALF_UP));
        data.put("activeOrders", activeOrders);
        data.put("draftOrders", draftOrders);
        data.put("completedOrders", completedOrders);
        data.put("planQty", planQty);
        data.put("doneQty", doneQty);
        data.put("orderProgress", planQty == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(doneQty).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(planQty), 2, RoundingMode.HALF_UP));
        data.put("deviceTotal", devices.size());
        data.put("runningDevices", runningDevices);
        data.put("faultDevices", faultDevices);
        data.put("deviceUtilization", devices.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(runningDevices).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(devices.size()), 2, RoundingMode.HALF_UP));
        data.put("passRate30", passRate);
        data.put("unhandledAlarms", unhandledAlarms);
        data.put("stockAlertCount", stockAlerts.size());
        data.put("openSalesOrders", openSalesOrders);
        return Result.ok(data);
    }

    /** 近 N 天产量趋势 */
    @GetMapping("/output-trend")
    public Result<List<Map<String, Object>>> outputTrend(@RequestParam(defaultValue = "7") Integer days) {
        int range = Math.max(1, Math.min(days, 30));
        LocalDate start = LocalDate.now().minusDays(range - 1L);
        List<WorkReport> reports = reportMapper.selectList(new QueryWrapper<WorkReport>()
                .ge("report_time", start.atStartOfDay()));
        Map<String, int[]> byDate = new HashMap<>();
        for (int i = 0; i < range; i++) {
            byDate.put(start.plusDays(i).toString(), new int[]{0, 0, 0});
        }
        for (WorkReport report : reports) {
            String key = report.getReportTime().toLocalDate().toString();
            int[] value = byDate.get(key);
            if (value == null) {
                continue;
            }
            value[0] += nvl(report.getReportQty());
            value[1] += nvl(report.getGoodQty());
            value[2] += nvl(report.getBadQty());
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        byDate.forEach((date, value) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", date);
            row.put("total", value[0]);
            row.put("good", value[1]);
            row.put("bad", value[2]);
            rows.add(row);
        });
        rows.sort((a, b) -> String.valueOf(a.get("date")).compareTo(String.valueOf(b.get("date"))));
        return Result.ok(rows);
    }

    /** 设备状态分布 */
    @GetMapping("/device-status")
    public Result<List<Map<String, Object>>> deviceStatus() {
        Map<String, Long> counts = deviceMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(d -> d.getStatus() == null ? "UNKNOWN" : d.getStatus(),
                        Collectors.counting()));
        List<Map<String, Object>> rows = new ArrayList<>();
        counts.forEach((status, count) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("status", status);
            row.put("count", count);
            rows.add(row);
        });
        return Result.ok(rows);
    }

    /** 在制工单进度（含产品、车间名称） */
    @GetMapping("/order-progress")
    public Result<List<Map<String, Object>>> orderProgress() {
        List<WorkOrder> orders = workOrderMapper.selectList(new QueryWrapper<WorkOrder>()
                .in("status", "RELEASED", "RUNNING")
                .orderByAsc("priority").orderByDesc("id").last("limit 10"));
        Map<Long, Material> materials = materialMapper.selectList(null).stream()
                .collect(Collectors.toMap(Material::getId, m -> m, (a, b) -> a));
        Map<Long, Workshop> workshops = workshopMapper.selectList(null).stream()
                .collect(Collectors.toMap(Workshop::getId, w -> w, (a, b) -> a));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (WorkOrder order : orders) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", order.getId());
            row.put("orderNo", order.getOrderNo());
            row.put("planQty", order.getPlanQty());
            row.put("doneQty", order.getDoneQty());
            row.put("goodQty", order.getGoodQty());
            row.put("badQty", order.getBadQty());
            row.put("status", order.getStatus());
            row.put("priority", order.getPriority());
            row.put("planEnd", order.getPlanEnd());
            Material material = materials.get(order.getMaterialId());
            row.put("materialName", material == null ? null : material.getName());
            Workshop workshop = order.getWorkshopId() == null ? null : workshops.get(order.getWorkshopId());
            row.put("workshopName", workshop == null ? null : workshop.getName());
            int plan = nvl(order.getPlanQty());
            int done = nvl(order.getDoneQty());
            row.put("progress", plan == 0 ? 0
                    : BigDecimal.valueOf(done).multiply(BigDecimal.valueOf(100))
                            .divide(BigDecimal.valueOf(plan), 1, RoundingMode.HALF_UP).doubleValue());
            rows.add(row);
        }
        return Result.ok(rows);
    }

    /** 各工序完成量（识别瓶颈工序） */
    @GetMapping("/process-load")
    public Result<List<Map<String, Object>>> processLoad() {
        List<WorkReport> reports = reportMapper.selectList(new QueryWrapper<WorkReport>()
                .ge("report_time", LocalDate.now().minusDays(30).atStartOfDay()));
        Map<Long, Long> taskProcess = new HashMap<>();
        for (WorkOrderTask task : taskMapper.selectList(null)) {
            taskProcess.put(task.getId(), task.getProcessId());
        }
        Map<Long, Integer> processQty = new HashMap<>();
        for (WorkReport report : reports) {
            Long processId = taskProcess.get(report.getTaskId());
            if (processId == null) {
                continue;
            }
            processQty.merge(processId, nvl(report.getReportQty()), Integer::sum);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        List<Process> processes = processMapper.selectList(new QueryWrapper<Process>().orderByAsc("code"));
        for (Process process : processes) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("processId", process.getId());
            row.put("processName", process.getName());
            row.put("qty", processQty.getOrDefault(process.getId(), 0));
            rows.add(row);
        }
        return Result.ok(rows);
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
