// 数据访问层：页面只依赖这里的方法名，后端就绪后只需把实现换成 request.get/post
// 当前返回演示数据，保证前端可独立运行、可被基座直接加载
import * as mock from '../mock/alert'

const delay = (data) => new Promise((resolve) => setTimeout(() => resolve(data), 160))

function now() {
  return new Date().toLocaleString('zh-CN', { hour12: false })
}

// 流转记录：后端未就绪时在内存中累积，模拟分派后的时间线追加
const flowStore = JSON.parse(JSON.stringify(mock.flowRecords))

export function fetchJudgeRules() {
  // TODO 接入后端：return request.get('/alarm/rules')
  return delay([...mock.judgeRules])
}

export function runJudge() {
  // TODO 接入后端：return request.get('/alarm/judge')
  const jitter = (base, span) => (base + (Math.random() - 0.5) * span).toFixed(1)
  return delay(
    mock.judgeHits.map((item) => ({
      ...item,
      hitTime: now(),
      value: item.metric === '氨气' || item.metric === '温度' ? `${jitter(parseFloat(item.value), 1.6)} ${item.value.split(' ')[1]}` : item.value
    }))
  )
}

export function fetchAlarmLevels() {
  // TODO 接入后端：return request.get('/alarm/levels')
  return delay([...mock.alarmLevels])
}

export function saveAlarmLevels(levels) {
  // TODO 接入后端：逐个 return request.put(`/alarm/levels/${item.id}`, item)
  return delay({ updated: levels.length, savedAt: now() })
}

export function fetchPushChannels() {
  // TODO 接入后端：return request.get('/push/channels')
  return delay([...mock.pushChannels])
}

export function testSendChannel(channel) {
  // TODO 接入后端：return request.post(`/push/channels/${channel.id}/test`)（渠道落库后使用接口返回的 id）
  return delay({ ok: true, channel: channel.name, cost: `${(Math.random() * 1.5 + 0.2).toFixed(1)}s`, sentAt: now() })
}

export function fetchPushRecords() {
  // TODO 接入后端：POST /push/channels/{id}/test 只刷新渠道时间，推送记录接口待后端补充
  return delay([...mock.pushRecords])
}

export function fetchAlarmLogs(query) {
  // TODO 接入后端：return request.get('/alarm/logs', { params: { level, beginTime, endTime, pageNum, pageSize } })
  const [start, end] = query.range || []
  const rows = mock.alarmLogs.filter((row) => {
    if (query.level && row.level !== query.level) return false
    if (query.barn && row.barn !== query.barn) return false
    if (start && row.time < start) return false
    if (end && row.time > end) return false
    return true
  })
  return delay({ total: rows.length, rows })
}

export function fetchAlarmSources() {
  // TODO 接入后端：return request.get('/alarm/logs', { params: { status: '未处理', pageSize: 50 } })
  return delay([...mock.alarmSources])
}

export function fetchRecentWorkorders() {
  // TODO 接入后端：return request.get('/workorders')
  return delay([...mock.recentWorkorders])
}

export function createWorkorder(payload) {
  // TODO 接入后端：return request.post('/workorders', payload)
  return delay({
    orderNo: `WO-${Date.now()}`,
    createdBy: 'kongyujn2005',
    createdAt: now(),
    status: '待分派',
    ...payload
  })
}

export function fetchDispatchOrders() {
  // TODO 接入后端：return request.get('/workorders', { params: { status: '待分派' } })
  return delay([...mock.dispatchOrders])
}

export function fetchHandlers() {
  // TODO 接入后端：暂无处理人接口（assignee 为字符串），待后端补充 /workorders/handlers
  return delay([...mock.handlers])
}

export function fetchFlowRecords(orderNo) {
  // TODO 接入后端：return request.get(`/workorders/${orderNo}/flows`)
  return delay([...(flowStore[orderNo] || [])])
}

export function assignWorkorder(orderNo, payload) {
  // TODO 接入后端：return request.put(`/workorders/${orderNo}/dispatch`, { assignee, deadline })
  const assignedAt = now()
  if (!flowStore[orderNo]) flowStore[orderNo] = []
  flowStore[orderNo].push({
    time: assignedAt,
    title: '已分派',
    desc: `分派给 ${payload.handler}，要求 ${payload.limitHours} 小时内完成`,
    type: 'warning'
  })
  return delay({ orderNo, assignedAt, ...payload })
}

export function fetchProcessingOrders() {
  // TODO 接入后端：return request.get('/workorders', { params: { status: '处理中' } })
  return delay([...mock.processingOrders])
}

export function closeWorkorder(orderNo, payload) {
  // TODO 接入后端：return request.put(`/workorders/${orderNo}/close`, { remark, result })
  const closedAt = now()
  if (!flowStore[orderNo]) flowStore[orderNo] = []
  flowStore[orderNo].push({
    time: closedAt,
    title: '已闭环',
    desc: `处置措施：${payload.measure}；结果：${payload.result}；耗时 ${payload.hours} 小时`,
    type: 'success'
  })
  return delay({ orderNo, status: '已闭环', closedAt, ...payload })
}
