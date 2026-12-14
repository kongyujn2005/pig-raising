/**
 * 数据统计与报表分析子系统的后端接口（后端端口 8105，context-path /api）。
 *
 * 说明：课程演示阶段页面默认使用 src/mock/data.js 的本地数据渲染，
 * 后端联调时把对应页面的取数函数换成下面这些方法即可，页面结构不用改。
 */
import { request } from './index'

/** 概览 KPI；后端未启动时返回 null，页面自动回落到本地演示数据 */
export async function fetchOverview() {
  try {
    return await request('/stats/overview')
  } catch (e) {
    console.warn('[stat-report] 后端未连接，概览使用本地演示数据：', e.message)
    return null
  }
}

/** 报表中心列表 */
export function fetchReportTasks(limit = 10) {
  return request(`/report/tasks?limit=${limit}`)
}

/** 单个报表任务（轮询生成进度） */
export function fetchReportTask(id) {
  return request(`/report/tasks/${id}`)
}

/** 提交报表生成请求：{ reportType, periodStart, periodEnd, unitScope, reportName } */
export function createReportTask(payload) {
  return request('/report/tasks', {
    method: 'POST',
    body: JSON.stringify(payload)
  })
}

/** 能耗明细：最近 days 天，可按分类过滤 */
export function fetchEnergyDaily(days = 7, category = '') {
  const query = category ? `&category=${encodeURIComponent(category)}` : ''
  return request(`/energy/daily?days=${days}${query}`)
}

/** 能耗汇总：总用电、总用水、总费用与分项合计 */
export function fetchEnergySummary(days = 7, category = '') {
  const query = category ? `&category=${encodeURIComponent(category)}` : ''
  return request(`/energy/summary?days=${days}${query}`)
}
