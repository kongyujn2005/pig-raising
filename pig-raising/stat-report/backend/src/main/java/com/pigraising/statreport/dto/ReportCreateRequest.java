package com.pigraising.statreport.dto;

import javax.validation.constraints.NotBlank;

/**
 * 报表生成请求。前端「统计分析报表」页提交的字段。
 */
public class ReportCreateRequest {

    @NotBlank(message = "报表类型不能为空")
    /** 日报 / 周报 / 月报 */
    private String reportType;

    @NotBlank(message = "统计起始日期不能为空")
    /** yyyy-MM-dd */
    private String periodStart;

    @NotBlank(message = "统计结束日期不能为空")
    /** yyyy-MM-dd */
    private String periodEnd;

    /** 统计范围：分类或监测单元，逗号分隔；留空表示全部 */
    private String unitScope;

    /** 报表名称，留空则由后端按类型与周期自动生成 */
    private String reportName;

    public String getReportType() {
        return reportType;
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public String getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(String periodStart) {
        this.periodStart = periodStart;
    }

    public String getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(String periodEnd) {
        this.periodEnd = periodEnd;
    }

    public String getUnitScope() {
        return unitScope;
    }

    public void setUnitScope(String unitScope) {
        this.unitScope = unitScope;
    }

    public String getReportName() {
        return reportName;
    }

    public void setReportName(String reportName) {
        this.reportName = reportName;
    }
}
