package com.pigraising.alertworkorder.controller;

import com.pigraising.alertworkorder.common.Result;
import com.pigraising.alertworkorder.dto.CloseRequest;
import com.pigraising.alertworkorder.dto.DispatchRequest;
import com.pigraising.alertworkorder.dto.WorkOrderCreateRequest;
import com.pigraising.alertworkorder.entity.WorkOrder;
import com.pigraising.alertworkorder.entity.WorkOrderFlow;
import com.pigraising.alertworkorder.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 预警工单
 */
@RestController
@RequestMapping("/workorders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    /**
     * 工单列表：status 可选，取 待分派 / 处理中 / 已闭环
     */
    @GetMapping
    public Result<List<WorkOrder>> list(@RequestParam(required = false) String status) {
        return Result.success(workOrderService.list(status));
    }

    /**
     * 创建工单，请求体 {"barn":"1号栏舍","description":"氨气浓度持续超标","priority":"高","sourceAlarm":"氨气超限告警"}
     */
    @PostMapping
    public Result<WorkOrder> create(@Valid @RequestBody WorkOrderCreateRequest request) {
        return Result.success(workOrderService.create(request));
    }

    /**
     * 工单流转记录
     */
    @GetMapping("/{id}/flows")
    public Result<List<WorkOrderFlow>> flows(@PathVariable Long id) {
        if (workOrderService.findById(id) == null) {
            return Result.error(404, "工单不存在：" + id);
        }
        return Result.success(workOrderService.flows(id));
    }

    /**
     * 分派工单，请求体 {"assignee":"张伟","deadline":"2026-12-14 18:00:00"}
     */
    @PutMapping("/{id}/dispatch")
    public Result<WorkOrder> dispatch(@PathVariable Long id,
                                     @Valid @RequestBody DispatchRequest request) {
        WorkOrder order = workOrderService.findById(id);
        if (order == null) {
            return Result.error(404, "工单不存在：" + id);
        }
        if (WorkOrderService.STATUS_CLOSED.equals(order.getStatus())) {
            return Result.error(400, "工单已闭环，不能再分派");
        }
        return Result.success(workOrderService.dispatch(id, request));
    }

    /**
     * 闭环工单，请求体 {"remark":"已开窗通风并复测","result":"已恢复正常"}
     */
    @PutMapping("/{id}/close")
    public Result<WorkOrder> close(@PathVariable Long id,
                                   @Valid @RequestBody CloseRequest request) {
        WorkOrder order = workOrderService.findById(id);
        if (order == null) {
            return Result.error(404, "工单不存在：" + id);
        }
        if (WorkOrderService.STATUS_CLOSED.equals(order.getStatus())) {
            return Result.error(400, "工单已闭环，无需重复处置");
        }
        return Result.success(workOrderService.close(id, request));
    }
}
