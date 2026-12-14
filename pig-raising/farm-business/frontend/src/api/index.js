import request from './request'

// 栏舍
export const pageBarn = (params) => request.get('/barn/page', { params })
export const listBarn = () => request.get('/barn/list')
export const createBarn = (data) => request.post('/barn', data)
export const updateBarn = (data) => request.put('/barn', data)
export const deleteBarn = (id) => request.delete(`/barn/${id}`)

// 分区
export const pageZone = (params) => request.get('/zone/page', { params })
export const listZone = (params) => request.get('/zone/list', { params })
export const createZone = (data) => request.post('/zone', data)
export const updateZone = (data) => request.put('/zone', data)
export const deleteZone = (id) => request.delete(`/zone/${id}`)

// 畜禽档案
export const pageLivestock = (params) => request.get('/livestock/page', { params })
export const listLivestock = (params) => request.get('/livestock/list', { params })
export const createLivestock = (data) => request.post('/livestock', data)
export const updateLivestock = (data) => request.put('/livestock', data)
export const deleteLivestock = (id) => request.delete(`/livestock/${id}`)
export const transferLivestock = (data) => request.post('/livestock/transfer', data)
export const exitLivestock = (data) => request.post('/livestock/exit', data)
export const deathLivestock = (data) => request.post('/livestock/death', data)
export const livestockHistory = (id) => request.get(`/livestock/${id}/history`)
export const importLivestock = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/livestock/import', formData)
}

// 饲喂
export const pageFeedingPlan = (params) => request.get('/feeding/plan/page', { params })
export const createFeedingPlan = (data) => request.post('/feeding/plan', data)
export const updateFeedingPlan = (data) => request.put('/feeding/plan', data)
export const deleteFeedingPlan = (id) => request.delete(`/feeding/plan/${id}`)
export const executeFeedingPlan = (id, operator) => request.post(`/feeding/plan/${id}/execute`, null, { params: { operator } })
export const pageFeedingRecord = (params) => request.get('/feeding/record/page', { params })
export const createFeedingRecord = (data) => request.post('/feeding/record', data)
export const deleteFeedingRecord = (id) => request.delete(`/feeding/record/${id}`)
export const feedingStats = (days = 7) => request.get('/feeding/stats', { params: { days } })
export const feedingAnomaly = () => request.get('/feeding/anomaly')

// 饮水
export const reportWater = (data) => request.post('/water/report', data)
export const pageWaterRecord = (params) => request.get('/water/record/page', { params })
export const waterTrend = (params) => request.get('/water/trend', { params })
export const pageWaterAlert = (params) => request.get('/water/alert/page', { params })
export const handleWaterAlert = (id, data) => request.put(`/water/alert/${id}/handle`, data)
export const listThreshold = () => request.get('/water/threshold/list')
export const saveThreshold = (data) => request.post('/water/threshold', data)
export const simulateWater = (params) => request.post('/water/simulate', null, { params })

// 健康分析
export const healthOverview = (days = 7, category) => request.get('/health/overview', { params: { days, category: category || undefined } })

// 品类字典（三大分类 × 品种 × 传感器）
export const dictCategories = () => request.get('/dict/categories')

// 环境监测（IoT 多品类传感器）
export const reportIot = (data) => request.post('/iot/report', data)
export const iotMetricList = (category) => request.get('/iot/metric/list', { params: { category: category || undefined } })
export const iotDeviceList = (params) => request.get('/iot/device/list', { params })
export const pageIotRecord = (params) => request.get('/iot/record/page', { params })
export const iotTrend = (params) => request.get('/iot/trend', { params })
export const pageIotAlert = (params) => request.get('/iot/alert/page', { params })
export const handleIotAlert = (id, data) => request.put(`/iot/alert/${id}/handle`, data)
export const listIotThreshold = (params) => request.get('/iot/threshold/list', { params })
export const saveIotThreshold = (data) => request.post('/iot/threshold', data)
export const simulateIot = (params) => request.post('/iot/simulate', null, { params })

// 疫病上报
export const pageDisease = (params) => request.get('/disease/page', { params })
export const getDisease = (id) => request.get(`/disease/${id}`)
export const createDisease = (data) => request.post('/disease', data)
export const handleDisease = (id, data) => request.put(`/disease/${id}/handle`, data)

// 文件上传地址（供 el-upload 使用）
export const uploadUrl = '/api/file/upload'
export const uploadFile = (formData) => request.post('/file/upload', formData)
