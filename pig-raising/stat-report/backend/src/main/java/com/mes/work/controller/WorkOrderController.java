package com.mes.work.controller;

import com.mes.basic.entity.Device;
import com.mes.basic.entity.Process;
import com.mes.basic.mapper.DeviceMapper;
import com.mes.basic.mapper.ProcessMapper;
import com.mes.common.CrudController;
import com.mes.common.Result;
import com.mes.work.entity.WorkOrder;
import com.mes.work.entity.WorkOrderTask;
import com.mes.work.entity.WorkReport;
import com.mes.work.mapper.WorkOrderMapper;
import com.mes.work.service.WorkOrderService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 生产工单：下达 / 派工 / 报工 / 进度查询
 */
@RestController
@RequestMapping("/work-order")
public class WorkOrderController extends CrudController<WorkOrder> {

    private final WorkOrderService workOrderService;
    private final ProcessMapper processMapper;
    private final DeviceMapper deviceMapper;

    public WorkOrderController(WorkOrderMapper mapper, WorkOrderService workOrderService,
                               ProcessMapper processMapper, DeviceMapper deviceMapper) {
        super(mapper);
        this.workOrderService = workOrderService;
        this.processMapper = processMapper;
        this.deviceMapper = deviceMapper;
    }

    @Override
    protected Set<String> likeFields() {
        return Collections.singleton("orderNo");
    }

    @GetMapping("/{id}/detail")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        WorkOrder order = mapper.selectById(id);
        if (order == null) {
            return Result.fail("工单不存在");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("order", order);
        data.put("tasks", enrichTasks(workOrderService.tasks(id)));
        data.put("reports", workOrderService.reports(id));
        return Result.ok(data);
    }

    @GetMapping("/{id}/tasks")
    public Result<List<Map<String, Object>>> tasks(@PathVariable Long id) {
        return Result.ok(enrichTasks(workOrderService.tasks(id)));
    }

    @GetMapping("/{id}/reports")
    public Result<List<WorkReport>> reports(@PathVariable Long id) {
        return Result.ok(workOrderService.reports(id));
    }

    /** 由销售订单生成生产工单 */
    @PostMapping("/from-order/{salesOrderId}")
    public Result<WorkOrder> fromSalesOrder(@PathVariable Long salesOrderId) {
        return Result.ok(workOrderService.createFromSalesOrder(salesOrderId));
    }

    @PostMapping("/{id}/release")
    public Result<WorkOrder> release(@PathVariable Long id) {
        return Result.ok("工单已下达，工序任务已生成", workOrderService.release(id));
    }

    @PostMapping("/{id}/start")
    public Result<WorkOrder> start(@PathVariable Long id) {
        return Result.ok("工单已开工", workOrderService.start(id));
    }

    @PostMapping("/{id}/close")
    public Result<WorkOrder> close(@PathVariable Long id) {
        return Result.ok("工单已关闭", workOrderService.close(id));
    }

    @PostMapping("/task/{taskId}/assign")
    public Result<WorkOrderTask> assign(@PathVariable Long taskId, @RequestBody AssignRequest request) {
        return Result.ok("派工成功",
                workOrderService.assign(taskId, request.getDeviceId(), request.getOperator()));
    }

    @PostMapping("/task/{taskId}/report")
    public Result<WorkReport> report(@PathVariable Long taskId, @RequestBody ReportRequest request) {
        return Result.ok("报工成功",
                workOrderService.report(taskId, request.getGoodQty(), request.getBadQty(), request.getRemark()));
    }

    @Override
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        workOrderService.remove(id);
        return Result.ok();
    }

    /** 补齐工序名称、设备名称、车间名称，方便前端直接展示 */
    private List<Map<String, Object>> enrichTasks(List<WorkOrderTask> tasks) {
        Map<Long, String> processNames = processMapper.selectList(null).stream()
                .collect(Collectors.toMap(Process::getId, Process::getName, (a, b) -> a));
        Map<Long, String> deviceNames = deviceMapper.selectList(null).stream()
                .collect(Collectors.toMap(Device::getId, Device::getName, (a, b) -> a));
        return tasks.stream().map(task -> {
            Map<String, Object> row = new HashMap<>();
            row.put("id", task.getId());
            row.put("workOrderId", task.getWorkOrderId());
            row.put("seqNo", task.getSeqNo());
            row.put("processId", task.getProcessId());
            row.put("processName", processNames.get(task.getProcessId()));
            row.put("deviceId", task.getDeviceId());
            row.put("deviceName", deviceNames.get(task.getDeviceId()));
            row.put("planQty", task.getPlanQty());
            row.put("doneQty", task.getDoneQty());
            row.put("operator", task.getOperator());
            row.put("status", task.getStatus());
            row.put("planStart", task.getPlanStart());
            row.put("planEnd", task.getPlanEnd());
            row.put("remark", task.getRemark());
            return row;
        }).collect(Collectors.toList());
    }

    public static class AssignRequest {
        private Long deviceId;
        private String operator;

        public Long getDeviceId() {
            return deviceId;
        }

        public void setDeviceId(Long deviceId) {
            this.deviceId = deviceId;
        }

        public String getOperator() {
            return operator;
        }

        public void setOperator(String operator) {
            this.operator = operator;
        }
    }

    public static class ReportRequest {
        private Integer goodQty;
        private Integer badQty;
        private String remark;

        public Integer getGoodQty() {
            return goodQty;
        }

        public void setGoodQty(Integer goodQty) {
            this.goodQty = goodQty;
        }

        public Integer getBadQty() {
            return badQty;
        }

        public void setBadQty(Integer badQty) {
            this.badQty = badQty;
        }

        public String getRemark() {
            return remark;
        }

        public void setRemark(String remark) {
            this.remark = remark;
        }
    }
}
