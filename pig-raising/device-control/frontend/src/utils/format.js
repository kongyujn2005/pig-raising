export const deviceTypeMap = {
  FAN: '风机',
  PUMP: '水泵',
  AERATOR: '增氧机',
  VALVE: '灌溉阀',
  SENSOR: '传感器',
  CAMERA: '摄像头',
  OTHER: '其他'
}

export const categoryMap = {
  LIVESTOCK: '畜禽养殖',
  AQUACULTURE: '水产养殖',
  PLANTING: '设施种植'
}

export const categoryTone = {
  LIVESTOCK: 'warning',
  AQUACULTURE: 'primary',
  PLANTING: 'success'
}

export const sensorMap = {
  airTemp: '空气温度',
  airHumidity: '空气湿度',
  ammonia: '氨气',
  co2: '二氧化碳',
  h2s: '硫化氢',
  light: '光照',
  dust: '粉尘',
  waterTemp: '水温',
  dissolvedOxygen: '溶解氧',
  ph: 'pH',
  ammoniaNitrogen: '氨氮',
  nitrite: '亚硝酸盐',
  turbidity: '浊度',
  salinity: '盐度',
  soilTemp: '土壤温度',
  soilMoisture: '土壤水分',
  soilPh: '土壤pH',
  ec: 'EC电导率'
}

export const metricMap = {
  temperature: '温度',
  humidity: '湿度',
  airTemp: '空气温度',
  airHumidity: '空气湿度',
  ammonia: '氨气',
  co2: '二氧化碳',
  h2s: '硫化氢',
  light: '光照',
  dust: '粉尘',
  waterTemp: '水温',
  dissolvedOxygen: '溶解氧',
  ph: 'pH',
  ammoniaNitrogen: '氨氮',
  nitrite: '亚硝酸盐',
  turbidity: '浊度',
  salinity: '盐度',
  soilTemp: '土壤温度',
  soilMoisture: '土壤水分',
  soilPh: '土壤pH',
  ec: 'EC电导率'
}

export const sensorStatusMap = {
  NORMAL: { label: '正常', type: 'success', color: '#16a34a' },
  WARNING: { label: '关注', type: 'warning', color: '#f59e0b' },
  ALARM: { label: '异常', type: 'danger', color: '#e11d48' }
}

export function sensorLabel(code) {
  return sensorMap[code] || code || '--'
}

export function categoryLabel(code) {
  return categoryMap[code] || code || '--'
}

export const deviceStatusMap = {
  ONLINE: { label: '在线', type: 'success', color: '#16a34a' },
  OFFLINE: { label: '离线', type: 'info', color: '#94a3b8' },
  FAULT: { label: '故障', type: 'danger', color: '#e11d48' }
}

export const alarmLevelMap = {
  CRITICAL: { label: '严重', type: 'danger' },
  MAJOR: { label: '重要', type: 'warning' },
  MINOR: { label: '次要', type: 'info' }
}

export const alarmStatusMap = {
  OPEN: { label: '待处理', type: 'danger' },
  ACK: { label: '已确认', type: 'warning' },
  RESOLVED: { label: '已恢复', type: 'success' }
}

export const priorityMap = {
  EMERGENCY: { label: '应急自动', type: 'danger' },
  NORMAL: { label: '常规自动', type: 'primary' }
}

export const ruleStateMap = {
  IDLE: { label: '监听中', type: 'info' },
  LISTENING: { label: '监听中', type: 'info' },
  DEBOUNCING: { label: '防抖计时', type: 'warning' },
  COOLDOWN: { label: '动作冷却', type: 'info' },
  EXECUTING: { label: '指令执行', type: 'primary' },
  RUNNING: { label: '已生效', type: 'success' },
  PAUSED: { label: '人工锁定暂停', type: 'warning' },
  DISABLED: { label: '已停用', type: 'info' }
}

export const resultMap = {
  SUCCESS: { label: '执行成功', type: 'success' },
  FAILED: { label: '执行失败', type: 'danger' },
  RETRYING: { label: '重试中', type: 'warning' },
  SKIPPED: { label: '已跳过', type: 'info' },
  FAILOVER: { label: '备用切换', type: 'warning' }
}

export const videoEventMap = {
  HIGH_TEMP_VENT: '高温通风',
  VENT_STOP: '通风关停',
  LOW_OXYGEN: '溶氧不足增氧',
  IRRIGATION: '缺水灌溉',
  FAULT: '设备故障',
  MANUAL: '人工干预',
  OVER_TEMP: '高温应急'
}

export const sourceMap = {
  AUTO: '自动规则',
  MANUAL: '人工操作',
  SYSTEM: '系统兜底'
}

export function fmtTime(value, short = true) {
  if (!value) return '--'
  const text = String(value)
  return short && text.length >= 19 ? text.slice(11) : text
}

export function fmtFull(value) {
  return value || '--'
}

export function tempState(t) {
  if (t == null) return { label: '未知', color: '#94a3b8' }
  if (t >= 31) return { label: '严重高温', color: '#e11d48' }
  if (t >= 28) return { label: '偏高', color: '#f59e0b' }
  if (t <= 24) return { label: '偏低', color: '#3b82f6' }
  return { label: '适宜', color: '#16a34a' }
}

export function humidityState(h) {
  if (h == null) return { label: '未知', color: '#94a3b8' }
  if (h >= 80) return { label: '过湿', color: '#f59e0b' }
  if (h < 45) return { label: '偏干', color: '#3b82f6' }
  return { label: '适宜', color: '#16a34a' }
}
