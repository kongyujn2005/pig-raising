package com.smartfarm.warning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartfarm.warning.common.AlarmLevelUtil;
import com.smartfarm.warning.common.BusinessException;
import com.smartfarm.warning.dto.AcceptDTO;
import com.smartfarm.warning.dto.AssignDTO;
import com.smartfarm.warning.dto.HandleDTO;
import com.smartfarm.warning.entity.AlarmRecord;
import com.smartfarm.warning.entity.SysStaff;
import com.smartfarm.warning.entity.WorkOrder;
import com.smartfarm.warning.entity.WorkOrderFlow;
import com.smartfarm.warning.mapper.AlarmRecordMapper;
import com.smartfarm.warning.mapper.SysStaffMapper;
import com.smartfarm.warning.mapper.WorkOrderFlowMapper;
import com.smartfarm.warning.mapper.WorkOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 预警工单：创建、分派流转、闭环处置
 */
@Service
@RequiredArgsConstructor
public class WorkOrderService {

    private static final DateTimeFormatter NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final WorkOrderMapper orderMapper;
    private final WorkOrderFlowMapper flowMapper;
    private final AlarmRecordMapper alarmMapper;
    private final SysStaffMapper staffMapper;

    /**
     * 由告警创建工单（自动/手动共用）
     */
    @Transactional
    public WorkOrder createFromAlarm(AlarmRecord alarm, String creator) {
        if (alarm == null) {
            throw new BusinessException("告警不存在");
        }
        WorkOrder exists = orderMapper.selectOne(new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getAlarmId, alarm.getId())
                .last("limit 1"));
        if (exists != null) {
            throw new BusinessException("该告警已创建工单：" + exists.getOrderNo());
        }
        if (alarm.getStatus() != null && alarm.getStatus() == 3) {
            throw new BusinessException("告警已忽略，无法创建工单");
        }
        WorkOrder order = new WorkOrder();
        order.setOrderNo("WO" + LocalDateTime.now().format(NO_FORMATTER)
                + ThreadLocalRandom.current().nextInt(10, 100));
        order.setAlarmId(alarm.getId());
        order.setAlarmNo(alarm.getAlarmNo());
        order.setTitle(alarm.getBarnName() + alarm.getMetricName() + "异常处置");
        order.setContent(alarm.getAlarmContent());
        order.setLevel(alarm.getAlarmLevel());
        order.setStatus(0);
        order.setCreatorName(creator == null || creator.isEmpty() ? "系统自动" : creator);
        order.setDeadline(LocalDateTime.now().plusHours(AlarmLevelUtil.handleHours(alarm.getAlarmLevel())));
        orderMapper.insert(order);

        addFlow(order.getId(), "创建工单", null, 0, order.getCreatorName(), "由告警 " + alarm.getAlarmNo() + " 生成");

        alarm.setStatus(1);
        alarmMapper.updateById(alarm);
        return order;
    }

    /**
     * 分派工单
     */
    @Transactional
    public WorkOrder assign(Long orderId, AssignDTO dto) {
        WorkOrder order = getOrder(orderId);
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            throw new BusinessException("当前工单状态不允许分派");
        }
        SysStaff staff = staffMapper.selectById(dto.getHandlerId());
        if (staff == null || staff.getStatus() == null || staff.getStatus() != 1) {
            throw new BusinessException("处置人员不存在或已离岗");
        }
        int from = order.getStatus();
        order.setStatus(1);
        order.setHandlerId(staff.getId());
        order.setHandlerName(staff.getStaffName());
        order.setAssignTime(LocalDateTime.now());
        order.setDeadline(LocalDateTime.now().plusHours(AlarmLevelUtil.handleHours(order.getLevel())));
        orderMapper.updateById(order);

        String operator = operator(dto.getOperator(), "尹俊皓");
        addFlow(orderId, from == 0 ? "分派工单" : "重新分派", from, 1, operator,
                String.format("分派给%s（%s）%s", staff.getStaffName(), staff.getRole(),
                        dto.getRemark() == null ? "" : "：" + dto.getRemark()));
        return order;
    }

    /**
     * 处置完成，提交验收
     */
    @Transactional
    public WorkOrder handle(Long orderId, HandleDTO dto) {
        WorkOrder order = getOrder(orderId);
        if (order.getStatus() != 1) {
            throw new BusinessException("当前工单不在处理中，无法提交处置结果");
        }
        order.setStatus(2);
        order.setHandleResult(dto.getResult());
        order.setFinishTime(LocalDateTime.now());
        orderMapper.updateById(order);

        addFlow(orderId, "处置完成", 1, 2, operator(dto.getOperator(), order.getHandlerName()),
                dto.getResult());
        return order;
    }

    /**
     * 验收：通过则闭环关闭，驳回则退回处理中
     */
    @Transactional
    public WorkOrder accept(Long orderId, AcceptDTO dto) {
        WorkOrder order = getOrder(orderId);
        if (order.getStatus() != 2) {
            throw new BusinessException("当前工单不在待验收状态");
        }
        String operator = operator(dto.getOperator(), "尹俊皓");
        if (Boolean.TRUE.equals(dto.getPass())) {
            order.setStatus(3);
            order.setCloseTime(LocalDateTime.now());
            order.setAcceptRemark(dto.getRemark());
            order.setEvaluateScore(dto.getScore() == null ? 5 : dto.getScore());
            orderMapper.updateById(order);
            addFlow(orderId, "验收通过", 2, 3, operator,
                    dto.getRemark() == null ? "处置结果验收通过，工单闭环" : dto.getRemark());

            if (order.getAlarmId() != null) {
                AlarmRecord alarm = alarmMapper.selectById(order.getAlarmId());
                if (alarm != null) {
                    alarm.setStatus(2);
                    alarm.setCloseTime(LocalDateTime.now());
                    alarmMapper.updateById(alarm);
                }
            }
        } else {
            order.setStatus(1);
            order.setFinishTime(null);
            order.setHandleResult(null);
            orderMapper.updateById(order);
            addFlow(orderId, "验收驳回", 2, 1, operator,
                    dto.getRemark() == null ? "处置结果未通过验收，退回处理" : dto.getRemark());
        }
        return order;
    }

    public WorkOrder getOrder(Long id) {
        WorkOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("工单不存在");
        }
        return order;
    }

    public List<WorkOrderFlow> flows(Long orderId) {
        return flowMapper.selectList(new LambdaQueryWrapper<WorkOrderFlow>()
                .eq(WorkOrderFlow::getOrderId, orderId)
                .orderByAsc(WorkOrderFlow::getId));
    }

    private void addFlow(Long orderId, String action, Integer from, Integer to, String operator, String remark) {
        WorkOrderFlow flow = new WorkOrderFlow();
        flow.setOrderId(orderId);
        flow.setAction(action);
        flow.setFromStatus(from);
        flow.setToStatus(to);
        flow.setOperator(operator == null || operator.isEmpty() ? "系统" : operator);
        flow.setRemark(remark);
        flowMapper.insert(flow);
    }

    private String operator(String value, String defaultValue) {
        return value == null || value.isEmpty() ? defaultValue : value;
    }
}
