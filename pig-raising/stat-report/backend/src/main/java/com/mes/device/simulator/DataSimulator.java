package com.mes.device.simulator;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mes.basic.entity.Device;
import com.mes.basic.mapper.DeviceMapper;
import com.mes.device.entity.DeviceAlarm;
import com.mes.device.entity.DeviceTelemetry;
import com.mes.device.mapper.DeviceAlarmMapper;
import com.mes.device.mapper.DeviceTelemetryMapper;
import com.mes.work.entity.WorkOrder;
import com.mes.work.entity.WorkOrderTask;
import com.mes.work.mapper.WorkOrderMapper;
import com.mes.work.mapper.WorkOrderTaskMapper;
import com.mes.work.service.WorkOrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 设备数据采集模拟器：
 * 在没有真实 PLC / 网关接入的情况下，按固定周期为每台设备生成温度、转速、产量等采集数据，
 * 并随机产生设备状态切换与异常报警，用于驱动「设备监控」与「实时看板」。
 * <p>
 * 同时按周期对在制工单做「采集自动报工」，让看板的今日产量、工序进度保持鲜活数据。
 */
@Component
public class DataSimulator {

    private static final Logger log = LoggerFactory.getLogger(DataSimulator.class);

    private static final String[] ALARM_CODES = {"ALM-OVERHEAT", "ALM-VIBRATION", "ALM-PRESSURE", "ALM-MATERIAL"};
    private static final String[] ALARM_LEVELS = {"HIGH", "MEDIUM", "LOW"};

    private final DeviceMapper deviceMapper;
    private final DeviceTelemetryMapper telemetryMapper;
    private final DeviceAlarmMapper alarmMapper;
    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderTaskMapper taskMapper;
    private final WorkOrderService workOrderService;

    @Value("${mes.simulator.enabled:true}")
    private boolean enabled;

    @Value("${mes.simulator.auto-report:true}")
    private boolean autoReport;

    public DataSimulator(DeviceMapper deviceMapper, DeviceTelemetryMapper telemetryMapper,
                         DeviceAlarmMapper alarmMapper, WorkOrderMapper workOrderMapper,
                         WorkOrderTaskMapper taskMapper, WorkOrderService workOrderService) {
        this.deviceMapper = deviceMapper;
        this.telemetryMapper = telemetryMapper;
        this.alarmMapper = alarmMapper;
        this.workOrderMapper = workOrderMapper;
        this.taskMapper = taskMapper;
        this.workOrderService = workOrderService;
    }

    /**
     * 采集自动报工：为在制工单的首道未完成工序按周期报工，保证今日产量与工序进度持续变化
     */
    @Scheduled(fixedDelayString = "${mes.simulator.auto-report-ms:30000}", initialDelay = 12000)
    public void autoProductionReport() {
        if (!enabled || !autoReport) {
            return;
        }
        List<WorkOrder> orders = workOrderMapper.selectList(new QueryWrapper<WorkOrder>()
                .in("status", "RELEASED", "RUNNING"));
        if (orders.isEmpty()) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int rounds = Math.min(orders.size(), 2);
        for (int i = 0; i < rounds; i++) {
            WorkOrder order = orders.get(random.nextInt(orders.size()));
            List<WorkOrderTask> tasks = taskMapper.selectList(new QueryWrapper<WorkOrderTask>()
                    .eq("work_order_id", order.getId())
                    .ne("status", "DONE")
                    .orderByAsc("seq_no"));
            if (tasks.isEmpty()) {
                continue;
            }
            WorkOrderTask task = tasks.get(0);
            int plan = task.getPlanQty() == null ? 0 : task.getPlanQty();
            int done = task.getDoneQty() == null ? 0 : task.getDoneQty();
            // 留 5% 余量，避免演示过程中把所有工单都跑成已完工
            int limit = plan > 0 ? (int) Math.floor(plan * 0.95) : Integer.MAX_VALUE;
            if (done >= limit) {
                continue;
            }
            int good = 4 + random.nextInt(9);
            int bad = random.nextInt(2);
            if (plan > 0 && done + good + bad > limit) {
                good = Math.max(limit - done, 1);
                bad = 0;
            }
            try {
                workOrderService.report(task.getId(), good, bad, "设备采集自动报工");
            } catch (Exception e) {
                log.debug("自动报工跳过：{}", e.getMessage());
            }
        }
    }

    @Scheduled(fixedDelayString = "${mes.simulator.interval-ms:5000}", initialDelay = 8000)
    public void collect() {
        if (!enabled) {
            return;
        }
        List<Device> devices = deviceMapper.selectList(null);
        LocalDateTime now = LocalDateTime.now();
        for (Device device : devices) {
            String status = device.getStatus() == null ? "IDLE" : device.getStatus();
            status = nextStatus(status);
            if (!status.equals(device.getStatus())) {
                device.setStatus(status);
                deviceMapper.updateById(device);
            }

            BigDecimal baseTemp = "注塑设备".equals(device.getDevType()) ? new BigDecimal("46")
                    : "冲压设备".equals(device.getDevType()) ? new BigDecimal("60")
                    : "包装设备".equals(device.getDevType()) ? new BigDecimal("31")
                            : new BigDecimal("34");
            boolean running = "RUNNING".equals(status);
            BigDecimal temperature = baseTemp
                    .add(BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble(-3, 5)))
                    .setScale(2, RoundingMode.HALF_UP);
            if ("FAULT".equals(status)) {
                temperature = temperature.add(new BigDecimal("14"));
            }
            BigDecimal speed = running
                    ? BigDecimal.valueOf(ThreadLocalRandom.current().nextInt(900, 1600)).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            int output = running ? ThreadLocalRandom.current().nextInt(0, 25) : 0;

            DeviceTelemetry telemetry = new DeviceTelemetry();
            telemetry.setDeviceId(device.getId());
            telemetry.setTemperature(temperature);
            telemetry.setSpeed(speed);
            telemetry.setOutputCount(output);
            telemetry.setRunSeconds(300);
            telemetry.setStatus(status);
            telemetry.setCollectTime(now);
            telemetryMapper.insert(telemetry);

            if ("FAULT".equals(status) && ThreadLocalRandom.current().nextInt(100) < 15) {
                raiseAlarm(device, now, "ALM-OVERHEAT", "HIGH",
                        "设备 " + device.getName() + " 温度异常，已自动停机");
            } else if ("RUNNING".equals(status) && ThreadLocalRandom.current().nextInt(100) < 4) {
                int idx = ThreadLocalRandom.current().nextInt(ALARM_CODES.length);
                raiseAlarm(device, now, ALARM_CODES[idx], ALARM_LEVELS[idx % 3],
                        "设备 " + device.getName() + " 采集参数超出阈值，请现场确认");
            }
        }
    }

    /** 清理历史采集数据，避免演示环境无限增长 */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanup() {
        if (!enabled) {
            return;
        }
        int deleted = telemetryMapper.delete(new QueryWrapper<DeviceTelemetry>()
                .lt("collect_time", LocalDateTime.now().minusDays(7)));
        log.info("清理 7 天前的设备采集数据 {} 条", deleted);
    }

    private void raiseAlarm(Device device, LocalDateTime now, String code, String level, String message) {
        DeviceAlarm last = alarmMapper.selectOne(new QueryWrapper<DeviceAlarm>()
                .eq("device_id", device.getId()).orderByDesc("alarm_time").last("limit 1"));
        if (last != null && last.getAlarmTime() != null
                && last.getAlarmTime().isAfter(now.minusMinutes(3))) {
            return;
        }
        DeviceAlarm alarm = new DeviceAlarm();
        alarm.setDeviceId(device.getId());
        alarm.setAlarmCode(code);
        alarm.setAlarmLevel(level);
        alarm.setMessage(message);
        alarm.setAlarmTime(now);
        alarm.setHandled(0);
        alarmMapper.insert(alarm);
    }

    private String nextStatus(String status) {
        int random = ThreadLocalRandom.current().nextInt(100);
        switch (status) {
            case "RUNNING":
                if (random < 5) {
                    return "IDLE";
                }
                if (random < 7) {
                    return "FAULT";
                }
                return "RUNNING";
            case "IDLE":
                if (random < 20) {
                    return "RUNNING";
                }
                return "IDLE";
            case "FAULT":
                if (random < 25) {
                    return "IDLE";
                }
                return "FAULT";
            default:
                return random < 40 ? "IDLE" : "OFFLINE";
        }
    }
}
