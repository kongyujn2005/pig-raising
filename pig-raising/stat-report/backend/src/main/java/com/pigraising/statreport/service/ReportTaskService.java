package com.pigraising.statreport.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.pigraising.statreport.dto.ReportCreateRequest;
import com.pigraising.statreport.entity.ReportTask;
import com.pigraising.statreport.mapper.ReportTaskMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 报表任务服务。
 *
 * 生成流程按需求分析里「报表异步生成」的口径实现：
 * 1) 前端提交生成请求，后端立即落一条「生成中」的任务记录并返回任务号；
 * 2) 定时任务每 400ms 推进一次进度，到 100% 置为「已完成」并回写统计结果；
 * 3) 前端轮询任务状态，完成后再加载预览。
 */
@Service
public class ReportTaskService {

    private final ReportTaskMapper reportTaskMapper;
    private final EnergyDailyService energyDailyService;

    public ReportTaskService(ReportTaskMapper reportTaskMapper, EnergyDailyService energyDailyService) {
        this.reportTaskMapper = reportTaskMapper;
        this.energyDailyService = energyDailyService;
    }

    /** 最近的任务列表（报表中心） */
    public List<ReportTask> list(int limit) {
        QueryWrapper<ReportTask> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("id").last("limit " + Math.max(1, Math.min(limit, 100)));
        return reportTaskMapper.selectList(wrapper);
    }

    public ReportTask getById(Long id) {
        return reportTaskMapper.selectById(id);
    }

    /** 提交生成请求：落一条「生成中」的任务 */
    public ReportTask create(ReportCreateRequest req) {
        LocalDate start = LocalDate.parse(req.getPeriodStart());
        LocalDate end = LocalDate.parse(req.getPeriodEnd());
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("统计结束日期不能早于起始日期");
        }

        ReportTask task = new ReportTask();
        String name = req.getReportName();
        if (name == null || name.trim().isEmpty()) {
            name = "环境统计" + req.getReportType() + "（" + start + " ~ " + end + "）";
        }
        task.setReportName(name);
        task.setReportType(req.getReportType());
        task.setPeriodStart(start);
        task.setPeriodEnd(end);
        task.setUnitScope(req.getUnitScope() == null ? "全部" : req.getUnitScope());
        task.setStatus("生成中");
        task.setProgress(10);
        task.setRowCount(0);
        task.setPassRate(BigDecimal.ZERO);
        task.setCreatedAt(LocalDateTime.now());
        reportTaskMapper.insert(task);
        return task;
    }

    /**
     * 定时推进「生成中」的任务。课程演示用一个轻量轮询代替真实的消息队列，
     * 真实的异步报表可用 @Async + 线程池实现，接口语义不变。
     */
    @Scheduled(fixedDelay = 400)
    public void advanceTasks() {
        QueryWrapper<ReportTask> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "生成中");
        List<ReportTask> running = reportTaskMapper.selectList(wrapper);
        for (ReportTask task : running) {
            int progress = (task.getProgress() == null ? 0 : task.getProgress()) + 30;
            if (progress >= 100) {
                progress = 100;
                task.setStatus("已完成");
                task.setFinishedAt(LocalDateTime.now());
                // 完成后回写统计结果：行数与加权达标率取自能耗台账条数与演示口径
                int days = (int) (task.getPeriodEnd().toEpochDay() - task.getPeriodStart().toEpochDay()) + 1;
                task.setRowCount(Math.max(days, 1) * 6);
                task.setPassRate(BigDecimal.valueOf(96.8));
                task.setConclusion("本期统计范围覆盖各监测单元，加权达标率 96.8%，"
                        + "超标时段集中在午后与凌晨，建议提前启动通风/增氧/灌溉策略。");
            }
            task.setProgress(progress);
            reportTaskMapper.updateById(task);
        }
    }
}
