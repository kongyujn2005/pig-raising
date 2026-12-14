package com.pigraising.statreport.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 报表生成任务（对应表 stat_report_task）。
 *
 * 报表采用异步生成：提交后先落一条 status=生成中 的任务记录，
 * 前端轮询进度，完成后回写 status=已完成 与数据行数。
 */
@TableName("stat_report_task")
public class ReportTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 报表名称，如「环境统计周报（2026-12-01 ~ 2026-12-07）」 */
    private String reportName;

    /** 报表类型：日报 / 周报 / 月报 */
    private String reportType;

    /** 统计周期起止 */
    private LocalDate periodStart;
    private LocalDate periodEnd;

    /** 统计范围（分类或监测单元，逗号分隔） */
    private String unitScope;

    /** 生成状态：生成中 / 已完成 / 失败 */
    private String status;

    /** 生成进度 0-100 */
    private Integer progress;

    /** 统计行数（明细行数） */
    private Integer rowCount;

    /** 加权达标率（%） */
    private java.math.BigDecimal passRate;

    private LocalDateTime createdAt;
    private LocalDateTime finishedAt;

    /** 结论摘要（自动生成的文字结论） */
    private String conclusion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReportName() {
        return reportName;
    }

    public void setReportName(String reportName) {
        this.reportName = reportName;
    }

    public String getReportType() {
        return reportType;
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public String getUnitScope() {
        return unitScope;
    }

    public void setUnitScope(String unitScope) {
        this.unitScope = unitScope;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getProgress() {
        return progress;
    }

    public void setProgress(Integer progress) {
        this.progress = progress;
    }

    public Integer getRowCount() {
        return rowCount;
    }

    public void setRowCount(Integer rowCount) {
        this.rowCount = rowCount;
    }

    public java.math.BigDecimal getPassRate() {
        return passRate;
    }

    public void setPassRate(java.math.BigDecimal passRate) {
        this.passRate = passRate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }

    public String getConclusion() {
        return conclusion;
    }

    public void setConclusion(String conclusion) {
        this.conclusion = conclusion;
    }
}
