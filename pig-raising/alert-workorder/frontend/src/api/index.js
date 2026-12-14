import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code !== 200) {
        ElMessage.error(body.message || '请求处理失败')
        return Promise.reject(new Error(body.message || '请求处理失败'))
      }
      return body.data
    }
    return body
  },
  (error) => {
    const message = error.response?.data?.message || error.message || '网络异常'
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default http

/* ---------------- 看板 ---------------- */
export const getOverview = () => http.get('/dashboard/overview')
export const getAlarmTrend = (days = 7) => http.get('/dashboard/alarm-trend', { params: { days } })
export const getLevelDistribution = (days = 7) => http.get('/dashboard/level-distribution', { params: { days } })
export const getOrderStatus = () => http.get('/dashboard/order-status')
export const getBarnRanking = (days = 7) => http.get('/dashboard/barn-ranking', { params: { days } })
export const getRecent = () => http.get('/dashboard/recent')

/* ---------------- 数据接入 ---------------- */
export const getLatest = (barnId) => http.get('/sensor/latest', { params: { barnId } })
export const getSensorData = (params) => http.get('/sensor/data', { params })
export const reportSensor = (data) => http.post('/sensor/report', data)
export const simulateSensor = (data) => http.post('/sensor/simulate', data)
export const getDevices = (barnId) => http.get('/sensor/devices', { params: { barnId } })

/* ---------------- 预警规则 ---------------- */
export const getRules = (params) => http.get('/rules', { params })
export const getRuleList = () => http.get('/rules/list')
export const createRule = (data) => http.post('/rules', data)
export const updateRule = (id, data) => http.put(`/rules/${id}`, data)
export const toggleRule = (id, enabled) => http.put(`/rules/${id}/toggle`, null, { params: { enabled } })
export const deleteRule = (id) => http.delete(`/rules/${id}`)

/* ---------------- 告警 ---------------- */
export const getAlarms = (params) => http.get('/alarms', { params })
export const getAlarmDetail = (id) => http.get(`/alarms/${id}`)
export const ignoreAlarm = (id, data) => http.post(`/alarms/${id}/ignore`, data)
export const alarmToOrder = (id, data) => http.post(`/alarms/${id}/order`, data)

/* ---------------- 推送 ---------------- */
export const getChannels = () => http.get('/push/channels')
export const updateChannel = (id, data) => http.put(`/push/channels/${id}`, data)
export const getPushLogs = (params) => http.get('/push/logs', { params })
export const resendPush = (id) => http.post(`/push/logs/${id}/resend`)

/* ---------------- 工单 ---------------- */
export const getOrders = (params) => http.get('/orders', { params })
export const getOrderDetail = (id) => http.get(`/orders/${id}`)
export const createOrderFromAlarm = (alarmId, operator) =>
  http.post('/orders/from-alarm', null, { params: { alarmId, operator } })
export const assignOrder = (id, data) => http.post(`/orders/${id}/assign`, data)
export const handleOrder = (id, data) => http.post(`/orders/${id}/handle`, data)
export const acceptOrder = (id, data) => http.post(`/orders/${id}/accept`, data)

/* ---------------- 基础数据 ---------------- */
export const getBarns = () => http.get('/base/barns')
export const getStaff = () => http.get('/base/staff')
