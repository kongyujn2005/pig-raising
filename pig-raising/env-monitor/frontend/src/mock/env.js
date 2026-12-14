// 环境感知与数据采集 —— 演示数据
// 后端（8101）就绪后删除本文件，并把 api/env.js 中的调用改为 request.get('/...) 真实接口

export const sensors = [
  { id: 1, code: 'TH-001', name: '1号栏舍温湿度传感器', protocol: 'Modbus-TCP', address: '192.168.1.11:502', type: '温湿度', online: true, lastTime: '2026-12-14 09:32:10' },
  { id: 2, code: 'NH3-001', name: '1号栏舍氨气传感器', protocol: 'Modbus-TCP', address: '192.168.1.12:502', type: '氨气', online: true, lastTime: '2026-12-14 09:32:08' },
  { id: 3, code: 'CO2-001', name: '2号栏舍二氧化碳传感器', protocol: 'MQTT', address: '192.168.1.21:1883', type: '二氧化碳', online: false, lastTime: '2026-12-14 08:10:41' },
  { id: 4, code: 'TH-002', name: '2号栏舍温湿度传感器', protocol: 'Modbus-TCP', address: '192.168.1.22:502', type: '温湿度', online: true, lastTime: '2026-12-14 09:32:05' },
  { id: 5, code: 'LI-001', name: '光照传感器', protocol: 'HTTP', address: '192.168.1.31:8080', type: '光照', online: true, lastTime: '2026-12-14 09:31:58' }
]

export const collectTasks = [
  { id: 1, name: '温湿度整点采集', sensorCode: 'TH-001', cron: '0 0 * * * ?', status: '运行中', lastRun: '2026-12-14 09:00:00', rows: 1024 },
  { id: 2, name: '氨气高频采集', sensorCode: 'NH3-001', cron: '0/30 * * * * ?', status: '运行中', lastRun: '2026-12-14 09:31:30', rows: 8452 },
  { id: 3, name: '二氧化碳采集', sensorCode: 'CO2-001', cron: '0/60 * * * * ?', status: '已暂停', lastRun: '2026-12-14 08:10:00', rows: 512 },
  { id: 4, name: '光照强度采集', sensorCode: 'LI-001', cron: '0/10 * * * * ?', status: '运行中', lastRun: '2026-12-14 09:31:50', rows: 3310 }
]

export const cleanRules = [
  { id: 1, name: '剔除空值', type: '空值过滤', field: 'temperature,humidity', action: '丢弃该行', enabled: true, hit: 37 },
  { id: 2, name: '温度越界剔除', type: '范围校验', field: 'temperature', action: '剔除 -20 ~ 60 之外', enabled: true, hit: 6 },
  { id: 3, name: '湿度越界剔除', type: '范围校验', field: 'humidity', action: '剔除 0 ~ 100 之外', enabled: true, hit: 2 },
  { id: 4, name: '重复数据去重', type: '去重', field: 'sensor_code,collect_time', action: '保留最新一条', enabled: false, hit: 0 }
]

export const realtimeMetrics = [
  { key: 'temperature', label: '舍内温度', value: 24.6, unit: '℃', min: 18, max: 28, trend: '平稳' },
  { key: 'humidity', label: '舍内湿度', value: 68.2, unit: '%', min: 40, max: 80, trend: '上升' },
  { key: 'ammonia', label: '氨气浓度', value: 12.4, unit: 'ppm', min: 0, max: 20, trend: '下降' },
  { key: 'co2', label: '二氧化碳', value: 875, unit: 'ppm', min: 300, max: 1500, trend: '平稳' },
  { key: 'light', label: '光照强度', value: 320, unit: 'lx', min: 100, max: 600, trend: '上升' }
]

export const realtimeRows = [
  { collectTime: '2026-12-14 09:32:10', sensorCode: 'TH-001', temperature: 24.6, humidity: 68.2, ammonia: null, co2: null },
  { collectTime: '2026-12-14 09:32:08', sensorCode: 'NH3-001', temperature: null, humidity: null, ammonia: 12.4, co2: null },
  { collectTime: '2026-12-14 09:32:05', sensorCode: 'TH-002', temperature: 23.9, humidity: 70.1, ammonia: null, co2: null },
  { collectTime: '2026-12-14 09:31:58', sensorCode: 'LI-001', temperature: null, humidity: null, ammonia: null, co2: null },
  { collectTime: '2026-12-14 09:31:50', sensorCode: 'CO2-001', temperature: null, humidity: null, ammonia: null, co2: 875 }
]

export const thresholds = [
  { id: 1, barn: '1号栏舍', metric: '温度', min: 18, max: 28, unit: '℃', level: '一般', updatedBy: 'system', updatedAt: '2026-12-10 10:00:00' },
  { id: 2, barn: '1号栏舍', metric: '湿度', min: 40, max: 80, unit: '%', level: '一般', updatedBy: 'system', updatedAt: '2026-12-10 10:00:00' },
  { id: 3, barn: '1号栏舍', metric: '氨气', min: 0, max: 20, unit: 'ppm', level: '严重', updatedBy: 'system', updatedAt: '2026-12-10 10:00:00' },
  { id: 4, barn: '2号栏舍', metric: '温度', min: 18, max: 27, unit: '℃', level: '一般', updatedBy: 'system', updatedAt: '2026-12-11 09:20:00' },
  { id: 5, barn: '2号栏舍', metric: '二氧化碳', min: 300, max: 1500, unit: 'ppm', level: '严重', updatedBy: 'system', updatedAt: '2026-12-11 09:20:00' }
]

export const templates = [
  { id: 1, name: '育肥猪夏季模板', scope: '育肥舍', metrics: 4, usedBy: 2, updatedAt: '2026-12-08 14:30:00', remark: '高温高湿环境，氨气阈值收紧' },
  { id: 2, name: '育肥猪冬季模板', scope: '育肥舍', metrics: 4, usedBy: 3, updatedAt: '2026-12-09 09:10:00', remark: '保温为主，注意氨气积聚' },
  { id: 3, name: '保育舍通用模板', scope: '保育舍', metrics: 5, usedBy: 1, updatedAt: '2026-12-05 16:45:00', remark: '温湿度要求更严格' },
  { id: 4, name: '母猪舍基础模板', scope: '母猪舍', metrics: 3, usedBy: 0, updatedAt: '2026-12-01 11:00:00', remark: '预留，待细化' }
]

export const historyRows = Array.from({ length: 24 }).map((_, index) => ({
  id: 1000 + index,
  collectTime: `2026-12-14 ${String(9 - Math.floor(index / 6)).padStart(2, '0')}:${String(59 - (index % 6) * 9).padStart(2, '0')}:00`,
  sensorCode: ['TH-001', 'NH3-001', 'TH-002', 'CO2-001'][index % 4],
  temperature: Number((23 + (index % 5) * 0.4).toFixed(1)),
  humidity: Number((65 + (index % 4) * 1.2).toFixed(1)),
  ammonia: Number((10 + (index % 6) * 0.6).toFixed(1)),
  co2: 820 + (index % 5) * 18
}))
