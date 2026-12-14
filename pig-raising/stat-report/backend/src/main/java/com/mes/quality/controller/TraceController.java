package com.mes.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mes.basic.entity.Device;
import com.mes.basic.entity.Material;
import com.mes.basic.entity.Process;
import com.mes.basic.mapper.DeviceMapper;
import com.mes.basic.mapper.MaterialMapper;
import com.mes.basic.mapper.ProcessMapper;
import com.mes.common.Result;
import com.mes.device.entity.DeviceAlarm;
import com.mes.device.mapper.DeviceAlarmMapper;
import com.mes.quality.entity.Defect;
import com.mes.quality.entity.Inspection;
import com.mes.quality.mapper.DefectMapper;
import com.mes.quality.mapper.InspectionMapper;
import com.mes.stock.entity.MaterialBatch;
import com.mes.stock.entity.StockTxn;
import com.mes.stock.mapper.MaterialBatchMapper;
import com.mes.stock.mapper.StockTxnMapper;
import com.mes.work.entity.WorkOrder;
import com.mes.work.entity.WorkOrderTask;
import com.mes.work.entity.WorkReport;
import com.mes.work.mapper.WorkOrderMapper;
import com.mes.work.mapper.WorkOrderTaskMapper;
import com.mes.work.mapper.WorkReportMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 质量溯源：
 * 1）按工单号正向追溯：领料批次 → 工序 → 报工 → 检验 / 缺陷
 * 2）按物料批次反向追溯：批次流向哪些工单，产生了哪些检验记录
 */
@RestController
@RequestMapping("/trace")
public class TraceController {

    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderTaskMapper taskMapper;
    private final WorkReportMapper reportMapper;
    private final InspectionMapper inspectionMapper;
    private final DefectMapper defectMapper;
    private final StockTxnMapper txnMapper;
    private final MaterialBatchMapper batchMapper;
    private final MaterialMapper materialMapper;
    private final ProcessMapper processMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceAlarmMapper alarmMapper;

    public TraceController(WorkOrderMapper workOrderMapper, WorkOrderTaskMapper taskMapper,
                           WorkReportMapper reportMapper, InspectionMapper inspectionMapper,
                           DefectMapper defectMapper, StockTxnMapper txnMapper,
                           MaterialBatchMapper batchMapper, MaterialMapper materialMapper,
                           ProcessMapper processMapper, DeviceMapper deviceMapper,
                           DeviceAlarmMapper alarmMapper) {
        this.workOrderMapper = workOrderMapper;
        this.taskMapper = taskMapper;
        this.reportMapper = reportMapper;
        this.inspectionMapper = inspectionMapper;
        this.defectMapper = defectMapper;
        this.txnMapper = txnMapper;
        this.batchMapper = batchMapper;
        this.materialMapper = materialMapper;
        this.processMapper = processMapper;
        this.deviceMapper = deviceMapper;
        this.alarmMapper = alarmMapper;
    }

    /** 按工单号追溯全链路 */
    @GetMapping("/order/{orderNo}")
    public Result<Map<String, Object>> byOrder(@PathVariable String orderNo) {
        WorkOrder order = workOrderMapper.selectOne(new QueryWrapper<WorkOrder>().eq("order_no", orderNo));
        if (order == null) {
            return Result.fail("工单不存在：" + orderNo);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        Map<String, Object> orderInfo = new LinkedHashMap<>();
        orderInfo.put("id", order.getId());
        orderInfo.put("orderNo", order.getOrderNo());
        orderInfo.put("planQty", order.getPlanQty());
        orderInfo.put("doneQty", order.getDoneQty());
        orderInfo.put("goodQty", order.getGoodQty());
        orderInfo.put("badQty", order.getBadQty());
        orderInfo.put("status", order.getStatus());
        orderInfo.put("planStart", order.getPlanStart());
        orderInfo.put("planEnd", order.getPlanEnd());
        Material material = materialMapper.selectById(order.getMaterialId());
        orderInfo.put("materialName", material == null ? null : material.getName());
        orderInfo.put("materialCode", material == null ? null : material.getCode());
        data.put("order", orderInfo);

        // 1. 领料批次
        List<StockTxn> issues = txnMapper.selectList(new QueryWrapper<StockTxn>()
                .eq("ref_no", order.getOrderNo()).eq("txn_type", "OUT").orderByAsc("txn_time"));
        List<Map<String, Object>> issueRows = new ArrayList<>();
        for (StockTxn txn : issues) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("txnNo", txn.getTxnNo());
            row.put("batchNo", txn.getBatchNo());
            row.put("qty", txn.getQty());
            row.put("txnTime", txn.getTxnTime());
            row.put("operator", txn.getOperator());
            Material txnMaterial = materialMapper.selectById(txn.getMaterialId());
            row.put("materialName", txnMaterial == null ? null : txnMaterial.getName());
            row.put("materialCode", txnMaterial == null ? null : txnMaterial.getCode());
            if (txn.getBatchNo() != null && !txn.getBatchNo().isEmpty()) {
                MaterialBatch batch = batchMapper.selectOne(new QueryWrapper<MaterialBatch>()
                        .eq("batch_no", txn.getBatchNo()));
                row.put("supplier", batch == null ? null : batch.getSupplier());
            }
            issueRows.add(row);
        }
        data.put("materialIssues", issueRows);

        // 2. 工序与设备
        List<WorkOrderTask> tasks = taskMapper.selectList(new QueryWrapper<WorkOrderTask>()
                .eq("work_order_id", order.getId()).orderByAsc("seq_no"));
        List<Map<String, Object>> taskRows = new ArrayList<>();
        for (WorkOrderTask task : tasks) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("seqNo", task.getSeqNo());
            row.put("processId", task.getProcessId());
            Process process = processMapper.selectById(task.getProcessId());
            row.put("processName", process == null ? null : process.getName());
            Device device = task.getDeviceId() == null ? null : deviceMapper.selectById(task.getDeviceId());
            row.put("deviceName", device == null ? null : device.getName());
            row.put("operator", task.getOperator());
            row.put("planQty", task.getPlanQty());
            row.put("doneQty", task.getDoneQty());
            row.put("status", task.getStatus());
            row.put("planStart", task.getPlanStart());
            row.put("planEnd", task.getPlanEnd());
            taskRows.add(row);
        }
        data.put("processes", taskRows);

        // 3. 报工记录
        List<WorkReport> reports = reportMapper.selectList(new QueryWrapper<WorkReport>()
                .eq("work_order_id", order.getId()).orderByDesc("report_time"));
        data.put("reports", reports);

        // 4. 检验与缺陷
        List<Inspection> inspections = inspectionMapper.selectList(new QueryWrapper<Inspection>()
                .eq("work_order_id", order.getId()).orderByDesc("inspect_time"));
        List<Map<String, Object>> inspectionRows = new ArrayList<>();
        for (Inspection inspection : inspections) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("inspection", inspection);
            row.put("defects", defectMapper.selectList(new QueryWrapper<Defect>()
                    .eq("inspection_id", inspection.getId())));
            inspectionRows.add(row);
        }
        data.put("inspections", inspectionRows);

        // 5. 关联设备报警
        List<Long> deviceIds = new ArrayList<>();
        for (WorkOrderTask task : tasks) {
            if (task.getDeviceId() != null && !deviceIds.contains(task.getDeviceId())) {
                deviceIds.add(task.getDeviceId());
            }
        }
        if (!deviceIds.isEmpty()) {
            List<DeviceAlarm> alarms = alarmMapper.selectList(new QueryWrapper<DeviceAlarm>()
                    .in("device_id", deviceIds).orderByDesc("alarm_time").last("limit 10"));
            data.put("alarms", alarms);
        } else {
            data.put("alarms", new ArrayList<>());
        }
        return Result.ok(data);
    }

    /** 按物料批次反查流向与质量记录 */
    @GetMapping("/batch/{batchNo}")
    public Result<Map<String, Object>> byBatch(@PathVariable String batchNo) {
        Map<String, Object> data = new LinkedHashMap<>();
        MaterialBatch batch = batchMapper.selectOne(new QueryWrapper<MaterialBatch>().eq("batch_no", batchNo));
        if (batch == null) {
            return Result.fail("批次不存在：" + batchNo);
        }
        Map<String, Object> batchInfo = new LinkedHashMap<>();
        batchInfo.put("batchNo", batch.getBatchNo());
        batchInfo.put("inQty", batch.getInQty());
        batchInfo.put("remainQty", batch.getRemainQty());
        batchInfo.put("supplier", batch.getSupplier());
        batchInfo.put("inDate", batch.getInDate());
        Material material = materialMapper.selectById(batch.getMaterialId());
        batchInfo.put("materialName", material == null ? null : material.getName());
        batchInfo.put("materialCode", material == null ? null : material.getCode());
        data.put("batch", batchInfo);

        List<StockTxn> txns = txnMapper.selectList(new QueryWrapper<StockTxn>()
                .eq("batch_no", batchNo).orderByAsc("txn_time"));
        List<Map<String, Object>> flows = new ArrayList<>();
        for (StockTxn txn : txns) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("txnNo", txn.getTxnNo());
            row.put("txnType", txn.getTxnType());
            row.put("qty", txn.getQty());
            row.put("refNo", txn.getRefNo());
            row.put("txnTime", txn.getTxnTime());
            row.put("operator", txn.getOperator());
            if (txn.getRefNo() != null && txn.getRefNo().startsWith("WO")) {
                WorkOrder order = workOrderMapper.selectOne(new QueryWrapper<WorkOrder>()
                        .eq("order_no", txn.getRefNo()));
                if (order != null) {
                    row.put("orderStatus", order.getStatus());
                    row.put("goodQty", order.getGoodQty());
                    row.put("badQty", order.getBadQty());
                    row.put("inspections", inspectionMapper.selectList(new QueryWrapper<Inspection>()
                            .eq("work_order_id", order.getId())));
                }
            }
            flows.add(row);
        }
        data.put("flows", flows);
        return Result.ok(data);
    }
}
