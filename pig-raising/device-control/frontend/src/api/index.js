import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 10000
})

http.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const msg = err.response?.data?.message || err.response?.data?.error || err.message || '网络请求失败'
    return Promise.reject(new Error(msg))
  }
)

export const api = {
  dashboard: {
    overview: () => http.get('/dashboard/overview')
  },
  devices: {
    list: (params) => http.get('/devices', { params }),
    meta: () => http.get('/devices/meta'),
    create: (data) => http.post('/devices', data),
    update: (id, data) => http.put(`/devices/${id}`, data),
    remove: (id) => http.delete(`/devices/${id}`),
    fault: (id, reason) => http.post(`/devices/${id}/fault`, { reason }),
    recover: (id) => http.post(`/devices/${id}/recover`)
  },
  rules: {
    list: () => http.get('/rules'),
    create: (data) => http.post('/rules', data),
    update: (id, data) => http.put(`/rules/${id}`, data),
    remove: (id) => http.delete(`/rules/${id}`),
    toggle: (id, enabled) => http.post(`/rules/${id}/toggle`, { enabled })
  },
  monitor: {
    snapshot: () => http.get('/monitor/snapshot'),
    telemetry: (houseId) => http.get('/monitor/telemetry', { params: { houseId } })
  },
  control: {
    state: () => http.get('/control/state'),
    manual: (data) => http.post('/control/manual', data),
    unlock: (data) => http.post('/control/unlock', data)
  },
  auto: {
    status: () => http.get('/auto/status'),
    logs: (limit = 60) => http.get('/auto/logs', { params: { limit } }),
    trace: (logId) => http.get(`/auto/trace/${logId}`),
    simulate: (data) => http.post('/auto/simulate', data)
  },
  alarms: {
    list: (params) => http.get('/alarms', { params }),
    ack: (id) => http.post(`/alarms/${id}/ack`),
    resolve: (id) => http.post(`/alarms/${id}/resolve`),
    workorder: (id) => http.post(`/alarms/${id}/workorder`)
  },
  videos: {
    cameras: () => http.get('/videos/cameras'),
    events: (limit = 40) => http.get('/videos/events', { params: { limit } })
  }
}
