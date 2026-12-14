export function fmtDateTime (value) {
  if (!value) return ''
  return String(value).replace('T', ' ').substring(0, 19)
}

export function fmtDate (value) {
  if (!value) return ''
  return String(value).replace('T', ' ').substring(0, 10)
}

export function fmtNumber (value, digits = 0) {
  if (value === null || value === undefined || value === '') return '-'
  const num = Number(value)
  if (Number.isNaN(num)) return value
  return num.toFixed(digits)
}

export const STATUS_TEXT = {
  DRAFT: '草稿',
  RELEASED: '已下达',
  RUNNING: '生产中',
  COMPLETED: '已完工',
  CLOSED: '已关闭',
  PENDING: '待开始',
  DONE: '已完成',
  NEW: '新建',
  PRODUCING: '生产中',
  NORMAL: '正常',
  FROZEN: '冻结',
  PASS: '合格',
  FAIL: '不合格',
  IN: '入库',
  OUT: '出库',
  IDLE: '待机',
  FAULT: '故障',
  OFFLINE: '离线',
  HIGH: '高',
  MEDIUM: '中',
  LOW: '低'
}

export const STATUS_TYPE = {
  DRAFT: 'info',
  RELEASED: 'warning',
  RUNNING: 'primary',
  COMPLETED: 'success',
  CLOSED: 'info',
  PENDING: 'info',
  DONE: 'success',
  NEW: 'info',
  PRODUCING: 'primary',
  PASS: 'success',
  FAIL: 'danger',
  IN: 'success',
  OUT: 'warning',
  RUNNING_DEV: 'success',
  IDLE: 'info',
  FAULT: 'danger',
  OFFLINE: 'info',
  HIGH: 'danger',
  MEDIUM: 'warning',
  LOW: 'info'
}

export function statusText (status) {
  return STATUS_TEXT[status] || status || ''
}

export function statusType (status, isDevice = false) {
  if (isDevice) {
    if (status === 'RUNNING') return 'success'
    if (status === 'FAULT') return 'danger'
    if (status === 'IDLE') return 'info'
    return 'info'
  }
  return STATUS_TYPE[status] || 'info'
}

export function percent (done, plan) {
  if (!plan || Number(plan) === 0) return 0
  return Math.round((Number(done) / Number(plan)) * 1000) / 10
}
