package com.smartfarm.warning.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartfarm.warning.common.BusinessException;
import com.smartfarm.warning.common.PageResult;
import com.smartfarm.warning.common.Result;
import com.smartfarm.warning.dto.AcceptDTO;
import com.smartfarm.warning.dto.AssignDTO;
import com.smartfarm.warning.dto.HandleDTO;
import com.smartfarm.warning.entity.AlarmRecord;
import com.smartfarm.warning.entity.WorkOrder;
import com.smartfarm.warning.mapper.AlarmRecordMapper;
import com.smartfarm.warning.mapper.WorkOrderMapper;
import com.smartfarm.warning.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 预警工单：创建、分派流转、闭环处置
 */
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderMapper orderMapper;
    private final AlarmRecordMapper alarmMapper;
    private final WorkOrderService workOrderService;

    @GetMapping
    public Result<PageResult<WorkOrder>> page(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) Integer status,
                                              @RequestParam(required = false) Integer level,
                                              @RequestParam(required = false) String keyword) {
        Page<WorkOrder> p = orderMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<WorkOrder>()
                        .eq(status != null, WorkOrder::getStatus, status)
                        .eq(level != null, WorkOrder::getLevel, level)
                        .and(keyword != null && !keyword.isEmpty(), w -> w
                                .like(WorkOrder::getOrderNo, keyword)
                                .or().like(WorkOrder::getTitle, keyword)
                                .or().like(WorkOrder::getHandlerName, keyword))
                        .orderByDesc(WorkOrder::getCreateTime));
        return Result.success(new PageResult<>(p.getTotal(), p.getRecords()));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        WorkOrder order = workOrderService.getOrder(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("flows", workOrderService.flows(id));
        AlarmRecord alarm = order.getAlarmId() == null ? null : alarmMapper.selectById(order.getAlarmId());
        result.put("alarm", alarm);
        return Result.success(result);
    }

    @PostMapping("/from-alarm")
    public Result<WorkOrder> createFromAlarm(@RequestParam Long alarmId,
                                             @RequestParam(required = false) String operator) {
        AlarmRecord alarm = alarmMapper.selectById(alarmId);
        if (alarm == null) {
            throw new BusinessException("告警记录不存在");
        }
        return Result.success(workOrderService.createFromAlarm(alarm, operator));
    }

    @PostMapping("/{id}/assign")
    public Result<WorkOrder> assign(@PathVariable Long id, @Valid @RequestBody AssignDTO dto) {
        return Result.success(workOrderService.assign(id, dto));
    }

    @PostMapping("/{id}/handle")
    public Result<WorkOrder> handle(@PathVariable Long id, @Valid @RequestBody HandleDTO dto) {
        return Result.success(workOrderService.handle(id, dto));
    }

    @PostMapping("/{id}/accept")
    public Result<WorkOrder> accept(@PathVariable Long id, @Valid @RequestBody AcceptDTO dto) {
        return Result.success(workOrderService.accept(id, dto));
    }
}
