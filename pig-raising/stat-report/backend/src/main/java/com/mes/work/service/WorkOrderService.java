package com.mes.work.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mes.basic.entity.Route;
import com.mes.basic.mapper.RouteMapper;
import com.mes.common.AuthContext;
import com.mes.common.BizException;
import com.mes.common.NoUtil;
import com.mes.order.entity.SalesOrder;
import com.mes.order.mapper.SalesOrderMapper;
import com.mes.work.entity.WorkOrder;
import com.mes.work.entity.WorkOrderTask;
import com.mes.work.entity.WorkReport;
import com.mes.work.mapper.WorkOrderMapper;
import com.mes.work.mapper.WorkOrderTaskMapper;
import com.mes.work.mapper.WorkReportMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 生产工单业务：由销售订单生成工单、工单下达（按工艺路线生成工序任务）、派工、报工
 */
@Service
public class WorkOrderService {

    private final WorkOrderMapper orderMapper;
    private final WorkOrderTaskMapper taskMapper;
    private final WorkReportMapper reportMapper;
    private final RouteMapper routeMapper;
    private final SalesOrderMapper salesOrderMapper;

    public WorkOrderService(WorkOrderMapper orderMapper, WorkOrderTaskMapper taskMapper,
                            WorkReportMapper reportMapper, RouteMapper routeMapper,
                            SalesOrderMapper salesOrderMapper) {
        this.orderMapper = orderMapper;
        this.taskMapper = taskMapper;
        this.reportMapper = reportMapper;
        this.routeMapper = routeMapper;
        this.salesOrderMapper = salesOrderMapper;
    }

    /** 由销售订单生成生产工单（草稿） */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrder createFromSalesOrder(Long salesOrderId) {
        SalesOrder salesOrder = salesOrderMapper.selectById(salesOrderId);
        if (salesOrder == null) {
            throw new BizException("销售订单不存在");
        }
        WorkOrder order = new WorkOrder();
        order.setOrderNo(NoUtil.generate("WO"));
        order.setSalesOrderId(salesOrder.getId());
        order.setMaterialId(salesOrder.getMaterialId());
        order.setPlanQty(salesOrder.getQty());
        order.setDoneQty(0);
        order.setGoodQty(0);
        order.setBadQty(0);
        order.setStatus("DRAFT");
        order.setPriority(2);
        order.setPlanStart(LocalDateTime.now().withMinute(0).withSecond(0).withNano(0));
        order.setPlanEnd(salesOrder.getDeliveryDate());
        order.setRemark("由销售订单 " + salesOrder.getOrderNo() + " 生成");
        orderMapper.insert(order);
        return order;
    }

    /** 工单下达：按产品工艺路线生成工序任务 */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrder release(Long id) {
        WorkOrder order = requireOrder(id);
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BizException("只有草稿状态的工单可以下达，当前状态：" + order.getStatus());
        }
        List<Route> routes = routeMapper.selectList(new QueryWrapper<Route>()
                .eq("material_id", order.getMaterialId()).orderByAsc("seq_no"));
        if (routes.isEmpty()) {
            throw new BizException("该产品尚未维护工艺路线，请先在「工艺路线」中配置");
        }
        LocalDateTime cursor = order.getPlanStart() == null ? LocalDateTime.now() : order.getPlanStart();
        for (Route route : routes) {
            WorkOrderTask task = new WorkOrderTask();
            task.setWorkOrderId(order.getId());
            task.setSeqNo(route.getSeqNo());
            task.setProcessId(route.getProcessId());
            task.setPlanQty(order.getPlanQty());
            task.setDoneQty(0);
            task.setStatus("PENDING");
            task.setPlanStart(cursor);
            double hours = route.getStdHours() == null ? 1.0 : route.getStdHours().doubleValue()
                    * Math.max(order.getPlanQty(), 1);
            cursor = cursor.plusMinutes(Math.max((long) (hours * 60), 30));
            task.setPlanEnd(cursor);
            taskMapper.insert(task);
        }
        order.setStatus("RELEASED");
        orderMapper.updateById(order);
        return order;
    }

    /** 开工 */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrder start(Long id) {
        WorkOrder order = requireOrder(id);
        if (!"RELEASED".equals(order.getStatus())) {
            throw new BizException("只有已下达的工单可以开工，当前状态：" + order.getStatus());
        }
        order.setStatus("RUNNING");
        orderMapper.updateById(order);
        syncSalesOrder(order);
        return order;
    }

    /** 关闭工单 */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrder close(Long id) {
        WorkOrder order = requireOrder(id);
        if (!"COMPLETED".equals(order.getStatus()) && !"RUNNING".equals(order.getStatus())) {
            throw new BizException("只有生产中或已完工的工单可以关闭");
        }
        order.setStatus("CLOSED");
        orderMapper.updateById(order);
        return order;
    }

    /** 派工：给工序任务指定设备与操作工 */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrderTask assign(Long taskId, Long deviceId, String operator) {
        WorkOrderTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BizException("工序任务不存在");
        }
        if ("DONE".equals(task.getStatus())) {
            throw new BizException("该工序已完成，无需派工");
        }
        task.setDeviceId(deviceId);
        task.setOperator(operator);
        if (task.getStatus() == null || "PENDING".equals(task.getStatus())) {
            task.setStatus("RUNNING");
        }
        taskMapper.updateById(task);
        WorkOrder order = requireOrder(task.getWorkOrderId());
        if ("RELEASED".equals(order.getStatus())) {
            order.setStatus("RUNNING");
            orderMapper.updateById(order);
            syncSalesOrder(order);
        }
        return task;
    }

    /** 报工：累加工序任务与工单完成量，并记录报工流水 */
    @Transactional(rollbackFor = Exception.class)
    public WorkReport report(Long taskId, Integer goodQty, Integer badQty, String remark) {
        if (taskId == null) {
            throw new BizException("缺少工序任务 ID");
        }
        int good = goodQty == null ? 0 : goodQty;
        int bad = badQty == null ? 0 : badQty;
        if (good < 0 || bad < 0) {
            throw new BizException("报工数量不能为负数");
        }
        if (good + bad <= 0) {
            throw new BizException("请填写报工数量");
        }
        WorkOrderTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BizException("工序任务不存在");
        }
        if ("DONE".equals(task.getStatus())) {
            throw new BizException("该工序任务已完成");
        }
        WorkOrder order = requireOrder(task.getWorkOrderId());
        if ("DRAFT".equals(order.getStatus())) {
            throw new BizException("工单尚未下达，无法报工");
        }

        int taskDone = (task.getDoneQty() == null ? 0 : task.getDoneQty()) + good + bad;
        task.setDoneQty(taskDone);
        int planQty = task.getPlanQty() == null ? 0 : task.getPlanQty();
        task.setStatus(planQty > 0 && taskDone >= planQty ? "DONE" : "RUNNING");
        if (task.getOperator() == null || task.getOperator().isEmpty()) {
            task.setOperator(AuthContext.name());
        }
        taskMapper.updateById(task);

        WorkReport report = new WorkReport();
        report.setTaskId(task.getId());
        report.setWorkOrderId(order.getId());
        report.setReportQty(good + bad);
        report.setGoodQty(good);
        report.setBadQty(bad);
        report.setOperator(AuthContext.name());
        report.setReportTime(LocalDateTime.now());
        report.setRemark(remark);
        reportMapper.insert(report);

        order.setDoneQty((order.getDoneQty() == null ? 0 : order.getDoneQty()) + good + bad);
        order.setGoodQty((order.getGoodQty() == null ? 0 : order.getGoodQty()) + good);
        order.setBadQty((order.getBadQty() == null ? 0 : order.getBadQty()) + bad);
        if (order.getPlanQty() != null && order.getDoneQty() >= order.getPlanQty()) {
            order.setStatus("COMPLETED");
        } else if ("RELEASED".equals(order.getStatus())) {
            order.setStatus("RUNNING");
        }
        orderMapper.updateById(order);
        syncSalesOrder(order);
        return report;
    }

    /** 删除工单（仅草稿，联动删除工序任务） */
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        WorkOrder order = requireOrder(id);
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BizException("只有草稿状态的工单可以删除");
        }
        taskMapper.delete(new QueryWrapper<WorkOrderTask>().eq("work_order_id", id));
        orderMapper.deleteById(id);
    }

    public List<WorkOrderTask> tasks(Long workOrderId) {
        return taskMapper.selectList(new QueryWrapper<WorkOrderTask>()
                .eq("work_order_id", workOrderId).orderByAsc("seq_no"));
    }

    public List<WorkReport> reports(Long workOrderId) {
        return reportMapper.selectList(new QueryWrapper<WorkReport>()
                .eq("work_order_id", workOrderId).orderByDesc("report_time"));
    }

    private WorkOrder requireOrder(Long id) {
        WorkOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException("工单不存在");
        }
        return order;
    }

    /** 工单进入生产后同步销售订单状态 */
    private void syncSalesOrder(WorkOrder order) {
        if (order.getSalesOrderId() == null) {
            return;
        }
        SalesOrder salesOrder = salesOrderMapper.selectById(order.getSalesOrderId());
        if (salesOrder == null) {
            return;
        }
        String status = "COMPLETED".equals(order.getStatus()) || "CLOSED".equals(order.getStatus())
                ? "DONE" : "PRODUCING";
        if (!status.equals(salesOrder.getStatus())) {
            salesOrder.setStatus(status);
            salesOrderMapper.updateById(salesOrder);
        }
    }
}
