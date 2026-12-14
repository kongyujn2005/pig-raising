// 数据访问层：页面只依赖这里的方法名，后端就绪后只需把实现换成 request.get/post
// 当前返回演示数据，保证前端可独立运行、可被基座直接加载
import * as mock from '../mock/env'

const delay = (data) => new Promise((resolve) => setTimeout(() => resolve(data), 160))

export function fetchSensors() {
  // TODO 接入后端：return request.get('/sensors')
  return delay([...mock.sensors])
}

export function fetchCollectTasks() {
  // TODO 接入后端：return request.get('/collect/tasks')
  return delay([...mock.collectTasks])
}

export function fetchCleanRules() {
  // TODO 接入后端：return request.get('/clean/rules')
  return delay([...mock.cleanRules])
}

export function fetchRealtimeMetrics() {
  // TODO 接入后端：return request.get('/data/realtime')
  const jitter = (base, span) => Number((base + (Math.random() - 0.5) * span).toFixed(1))
  return delay(
    mock.realtimeMetrics.map((item) => ({
      ...item,
      value: item.key === 'co2' || item.key === 'light' ? Math.round(jitter(item.value, item.value * 0.05)) : jitter(item.value, 1.2)
    }))
  )
}

export function fetchRealtimeRows() {
  // TODO 接入后端：return request.get('/data/realtime/rows')
  return delay([...mock.realtimeRows])
}

export function fetchThresholds() {
  // TODO 接入后端：return request.get('/thresholds')
  return delay([...mock.thresholds])
}

export function fetchTemplates() {
  // TODO 接入后端：return request.get('/threshold/templates')
  return delay([...mock.templates])
}

export function fetchHistory(query) {
  // TODO 接入后端：return request.get('/data/history', { params: query })
  const rows = mock.historyRows.filter((row) => {
    if (query.sensorCode && row.sensorCode !== query.sensorCode) return false
    return true
  })
  return delay({ total: rows.length, rows })
}
