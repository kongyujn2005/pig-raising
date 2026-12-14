package com.pigraising.alertworkorder.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pigraising.alertworkorder.dto.CloseRequest;
import com.pigraising.alertworkorder.dto.DispatchRequest;
import com.pigraising.alertworkorder.dto.WorkOrderCreateRequest;
import com.pigraising.alertworkorder.entity.WorkOrder;
import com.pigraising.alertworkorder.entity.WorkOrderFlow;
import com.pigraising.alertworkorder.mapper.WorkOrderFlowMapper;
import com.pigraising.alertworkorder.mapper.WorkOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 工单创建、分派、闭环与流转记录
 */
@Service
@RequiredArgsConstructor
public class WorkOrderService {

    public static final String STATUS_PENDING = "待分派";
    public static final String STATUS_PROCESSING = "处理中";
    public static final String STATUS_CLOSED = "已闭环";

    public static final String PRIORITY_DEFAULT = "中";
    public static final String OPERATOR_SYSTEM = "系统";
    public static final String OPERATOR_DISPATCHER = "调度员";
    public static final String OPERATOR_HANDLER = "处置人";

    /** 工单号前缀，格式 WO + yyyyMMdd + 3 位流水，如 WO20261214001 */
    private static final String ORDER_NO_PREFIX = "WO";

    private static final DateTimeFormatter ORDER_NO_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderFlowMapper workOrderFlowMapper;

    public List<WorkOrder> list(String status) {
        return workOrderMapper.selectList(Wrappers.<WorkOrder>lambdaQuery()
                .eq(StringUtils.hasText(status), WorkOrder::getStatus, status)
                .orderByDesc(WorkOrder::getCreatedAt)
                .orderByDesc(WorkOrder::getId));
    }

    public WorkOrder findById(Long id) {
        return workOrderMapper.selectById(id);
    }

    /**
     * 创建工单：指定处置人则直接进入处理中，否则等待分派
     */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrder create(WorkOrderCreateRequest request) {
        LocalDateTime now = LocalDateTime.now();
        boolean assigned = StringUtils.hasText(request.getAssignee());

        WorkOrder order = new WorkOrder();
        order.setOrderNo(nextOrderNo(now));
        order.setSourceAlarm(StringUtils.hasText(request.getSourceAlarm()) ? request.getSourceAlarm() : "手工创建");
        order.setBarn(request.getBarn());
        order.setDescription(request.getDescription());
        order.setPriority(StringUtils.hasText(request.getPriority()) ? request.getPriority() : PRIORITY_DEFAULT);
        order.setAssignee(assigned ? request.getAssignee() : null);
        order.setDeadline(request.getDeadline());
        order.setStatus(assigned ? STATUS_PROCESSING : STATUS_PENDING);
        order.setCreatedAt(now);
        workOrderMapper.insert(order);

        addFlow(order.getId(), "创建", OPERATOR_SYSTEM,
                "由告警「" + order.getSourceAlarm() + "」生成工单", now);
        if (assigned) {
            addFlow(order.getId(), "分派", OPERATOR_DISPATCHER,
                    "创建时直接分派给 " + order.getAssignee(), now);
        }
        return order;
    }

    /**
     * 分派工单：写入处置人与要求完成时间，状态置为处理中
     *
     * @return 更新后的工单，工单不存在返回 null
     */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrder dispatch(Long id, DispatchRequest request) {
        WorkOrder order = workOrderMapper.selectById(id);
        if (order == null) {
            return null;
        }
        order.setAssignee(request.getAssignee());
        order.setDeadline(request.getDeadline());
        order.setStatus(STATUS_PROCESSING);
        workOrderMapper.updateById(order);

        addFlow(order.getId(), "分派", OPERATOR_DISPATCHER,
                "分派给 " + request.getAssignee() + "，要求 " + request.getDeadline() + " 前完成",
                LocalDateTime.now());
        return order;
    }

    /**
     * 闭环工单：状态置为已闭环并记录闭环时间
     *
     * @return 更新后的工单，工单不存在返回 null
     */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrder close(Long id, CloseRequest request) {
        WorkOrder order = workOrderMapper.selectById(id);
        if (order == null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        order.setStatus(STATUS_CLOSED);
        order.setClosedAt(now);
        workOrderMapper.updateById(order);

        String remark = StringUtils.hasText(request.getResult())
                ? request.getRemark() + "；处置结果：" + request.getResult()
                : request.getRemark();
        addFlow(order.getId(), "闭环", OPERATOR_HANDLER, remark, now);
        return order;
    }

    /**
     * 工单流转记录，按时间正序
     */
    public List<WorkOrderFlow> flows(Long orderId) {
        return workOrderFlowMapper.selectList(Wrappers.<WorkOrderFlow>lambdaQuery()
                .eq(WorkOrderFlow::getOrderId, orderId)
                .orderByAsc(WorkOrderFlow::getCreatedAt)
                .orderByAsc(WorkOrderFlow::getId));
    }

    /**
     * 生成工单号：当天已有工单数 + 1 作为流水号
     */
    private String nextOrderNo(LocalDateTime now) {
        LocalDateTime dayStart = LocalDate.from(now).atStartOfDay();
        long todayCount = workOrderMapper.selectCount(Wrappers.<WorkOrder>lambdaQuery()
                .ge(WorkOrder::getCreatedAt, dayStart)
                .lt(WorkOrder::getCreatedAt, dayStart.plusDays(1)));
        return String.format("%s%s%03d", ORDER_NO_PREFIX, now.format(ORDER_NO_DATE), todayCount + 1);
    }

    private void addFlow(Long orderId, String node, String operator, String remark, LocalDateTime createdAt) {
        WorkOrderFlow flow = new WorkOrderFlow();
        flow.setOrderId(orderId);
        flow.setNode(node);
        flow.setOperator(operator);
        flow.setRemark(remark);
        flow.setCreatedAt(createdAt);
        workOrderFlowMapper.insert(flow);
    }
}
