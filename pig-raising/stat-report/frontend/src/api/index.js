import http from './http'

/** 通用增删改查 */
export function crud (path) {
  return {
    page: (params) => http.get(`${path}/page`, { params }),
    list: (params) => http.get(`${path}/list`, { params }),
    detail: (id) => http.get(`${path}/${id}`),
    create: (data) => http.post(`${path}/save`, data),
    update: (data) => http.put(`${path}/update`, data),
    remove: (id) => http.delete(`${path}/${id}`)
  }
}

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  me: () => http.get('/auth/me'),
  logout: () => http.post('/auth/logout')
}

export const workOrderApi = {
  ...crud('/work-order'),
  detail: (id) => http.get(`/work-order/${id}/detail`),
  tasks: (id) => http.get(`/work-order/${id}/tasks`),
  reports: (id) => http.get(`/work-order/${id}/reports`),
  fromSalesOrder: (salesOrderId) => http.post(`/work-order/from-order/${salesOrderId}`),
  release: (id) => http.post(`/work-order/${id}/release`),
  start: (id) => http.post(`/work-order/${id}/start`),
  close: (id) => http.post(`/work-order/${id}/close`),
  assign: (taskId, data) => http.post(`/work-order/task/${taskId}/assign`, data),
  report: (taskId, data) => http.post(`/work-order/task/${taskId}/report`, data)
}

export const stockApi = {
  inventoryPage: (params) => http.get('/stock/inventory/page', { params }),
  inventoryList: () => http.get('/stock/inventory/list'),
  alerts: () => http.get('/stock/alert'),
  issue: (data) => http.post('/stock/issue', data),
  receive: (data) => http.post('/stock/receive', data),
  txnPage: (params) => http.get('/stock/txn/page', { params }),
  txnList: (params) => http.get('/stock/txn/list', { params }),
  batchPage: (params) => http.get('/stock/batch/page', { params }),
  batchList: (params) => http.get('/stock/batch/list', { params })
}

export const inspectionApi = {
  page: (params) => http.get('/inspection/page', { params }),
  create: (data) => http.post('/inspection', data),
  remove: (id) => http.delete(`/inspection/${id}`),
  byOrder: (workOrderId) => http.get(`/inspection/by-order/${workOrderId}`),
  detail: (id) => http.get(`/inspection/${id}/detail`)
}

export const deviceApi = {
  latest: () => http.get('/telemetry/latest'),
  history: (params) => http.get('/telemetry/history', { params }),
  telemetryPage: (params) => http.get('/telemetry/page', { params }),
  alarmPage: (params) => http.get('/alarm/page', { params }),
  activeAlarms: () => http.get('/alarm/active'),
  unhandledCount: () => http.get('/alarm/unhandled-count'),
  handleAlarm: (id, data) => http.post(`/alarm/${id}/handle`, data || {})
}

export const dashboardApi = {
  overview: () => http.get('/dashboard/overview'),
  outputTrend: (days) => http.get('/dashboard/output-trend', { params: { days } }),
  deviceStatus: () => http.get('/dashboard/device-status'),
  orderProgress: () => http.get('/dashboard/order-progress'),
  processLoad: () => http.get('/dashboard/process-load')
}

export const reportApi = {
  output: (params) => http.get('/report/output', { params }),
  quality: (params) => http.get('/report/quality', { params }),
  device: (params) => http.get('/report/device', { params }),
  stockValue: () => http.get('/report/stock-value')
}

export const traceApi = {
  byOrder: (orderNo) => http.get(`/trace/order/${orderNo}`),
  byBatch: (batchNo) => http.get(`/trace/batch/${batchNo}`)
}

export const fileApi = {
  upload: (formData) => http.post('/file/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export default http
