/**
 * 模拟数据服务层（三大类 · 18 个品种）
 * ------------------------------------------------------------------
 * 说明：本子系统以“数据统计与报表分析”为核心，依赖环境采集、预警、能耗等
 * 上游模块的数据。课程演示阶段上游服务尚未联调，因此这里用确定性的伪随机
 * 生成器构造 14 天的环境采集数据、告警记录与能耗台账，数据结构与数据库设计
 * 文档保持一致。后续接入真实接口时，只需替换本文件中的取数函数。
 *
 * 监测对象按项目要求划分为三大类，每类 6 个品种，配套传感器各不相同：
 *   畜禽养殖：空气温度、空气湿度、氨气、二氧化碳、硫化氢、光照、粉尘
 *   水产养殖：水温、溶解氧、pH、氨氮、亚硝酸盐、浊度、盐度
 *   设施种植：空气温度、空气湿度、土壤温度、土壤水分、光照、二氧化碳、土壤 pH、EC 电导率
 */

/* ============================ 基础常量 ============================ */

/** 采集周期：10 分钟 */
export const STEP = 10 * 60 * 1000
/** 每日点数 */
export const DAY_POINTS = 144
/** 保留天数：数据保留 14 天，“近 7 日”与上一周期对比均有数据支撑 */
const KEEP_DAYS = 14

/** 示范基地信息（顶层数据隔离单位） */
export const FARM = {
  id: 'F2026001',
  name: '双城绿源现代农业示范基地',
  region: '黑龙江省哈尔滨市双城区',
  categoryCount: 3,
  unitCount: 18,
  speciesCount: 18,
  deviceCount: 126,
  onlineDevice: 123
}

/** 三大类：决定监测单元称谓、指标集合与能耗分项 */
export const CATEGORIES = [
  {
    key: 'livestock',
    name: '畜禽养殖',
    short: '畜禽',
    unitWord: '栏舍',
    color: '#14a06b',
    species: ['生猪', '肉鸡', '蛋鸡', '肉牛', '肉羊', '肉兔']
  },
  {
    key: 'aquatic',
    name: '水产养殖',
    short: '水产',
    unitWord: '池塘',
    color: '#2f7fe0',
    species: ['草鱼', '鲈鱼', '南美白对虾', '鲫鱼', '黄颡鱼', '中华绒螯蟹']
  },
  {
    key: 'planting',
    name: '设施种植',
    short: '种植',
    unitWord: '大棚',
    color: '#f5a524',
    species: ['番茄', '黄瓜', '生菜', '平菇', '草莓', '辣椒']
  }
]

export const CATEGORY_MAP = CATEGORIES.reduce((acc, c) => ((acc[c.key] = c), acc), {})

/* ============================ 指标定义 ============================ */

/**
 * min / max 为预警规则中的达标区间；range 为传感器量程。
 * dir = 'low' 表示“低于下限”才是异常（如溶解氧、土壤水分）。
 */
const M = (key, name, unit, min, max, range, decimals, color, dir = 'high') => ({
  key,
  name,
  unit,
  min,
  max,
  range,
  decimals,
  color,
  dir
})

/** 畜禽养殖传感器 */
const LIVESTOCK_METRICS = [
  M('airTemp', '空气温度', '℃', 18, 28, [0, 45], 1, '#f25c54'),
  M('airHumi', '空气湿度', '%RH', 45, 75, [0, 100], 0, '#2f7fe0'),
  M('nh3', '氨气', 'ppm', 0, 20, [0, 80], 1, '#f5a524'),
  M('co2', '二氧化碳', 'ppm', 300, 1500, [0, 5000], 0, '#8b5cf6'),
  M('h2s', '硫化氢', 'ppm', 0, 5, [0, 20], 2, '#14a06b'),
  M('light', '光照', 'lx', 0, 350, [0, 1200], 0, '#00b8d9'),
  M('dust', '粉尘', 'mg/m³', 0, 2, [0, 10], 2, '#8d6e63')
]

/** 水产养殖传感器 */
const AQUATIC_METRICS = [
  M('waterTemp', '水温', '℃', 12, 24, [0, 40], 1, '#f25c54'),
  M('do', '溶解氧', 'mg/L', 5, 14, [0, 16], 2, '#2f7fe0', 'low'),
  M('ph', '水体pH', '', 6.5, 8.8, [0, 14], 2, '#14a06b'),
  M('nh3n', '氨氮', 'mg/L', 0, 0.5, [0, 3], 3, '#f5a524'),
  M('no2', '亚硝酸盐', 'mg/L', 0, 0.1, [0, 1], 3, '#8b5cf6'),
  M('turbidity', '浊度', 'NTU', 0, 30, [0, 120], 0, '#8d6e63'),
  M('salinity', '盐度', '‰', 0, 30, [0, 45], 1, '#00b8d9')
]

/** 设施种植传感器（空气温度、二氧化碳与畜禽共用同一指标定义） */
const PLANTING_METRICS = [
  M('airTemp', '空气温度', '℃', 18, 28, [0, 45], 1, '#f25c54'),
  M('plantHumi', '空气湿度', '%RH', 50, 85, [0, 100], 0, '#2f7fe0'),
  M('soilTemp', '土壤温度', '℃', 15, 26, [0, 45], 1, '#8d6e63'),
  M('soilMoisture', '土壤水分', '%', 45, 75, [0, 100], 0, '#14a06b', 'low'),
  M('plantLight', '光照', 'lx', 0, 40000, [0, 80000], 0, '#00b8d9'),
  M('co2', '二氧化碳', 'ppm', 300, 1500, [0, 5000], 0, '#8b5cf6'),
  M('soilPh', '土壤pH', '', 6.0, 7.5, [3, 10], 2, '#f5a524'),
  M('ec', 'EC电导率', 'mS/cm', 1.0, 3.5, [0, 8], 2, '#8b5cf6')
]

/** 全量指标（20 项），三大类共用其中的子集；按 key 去重（空气温度、二氧化碳被两类共用） */
export const METRICS = (() => {
  const map = new Map()
  ;[...LIVESTOCK_METRICS, ...AQUATIC_METRICS, ...PLANTING_METRICS].forEach((m) => {
    if (!map.has(m.key)) map.set(m.key, m)
  })
  return [...map.values()]
})()
export const METRIC_MAP = METRICS.reduce((acc, m) => ((acc[m.key] = m), acc), {})

/** 各分类的指标集合 */
export const CATEGORY_METRICS = {
  livestock: LIVESTOCK_METRICS.map((m) => m.key),
  aquatic: AQUATIC_METRICS.map((m) => m.key),
  planting: PLANTING_METRICS.map((m) => m.key)
}

/** 各分类的传感器清单（界面展示用） */
export const CATEGORY_SENSORS = {
  livestock: '空气温度、空气湿度、氨气、二氧化碳、硫化氢、光照、粉尘',
  aquatic: '水温、溶解氧、pH、氨氮、亚硝酸盐、浊度、盐度',
  planting: '空气温度、空气湿度、土壤温度、土壤水分、光照、二氧化碳、土壤 pH、EC 电导率'
}

/* ============================ 监测单元 ============================ */

const U = (id, name, category, species, scale, scaleUnit, area, keeper) => ({
  id,
  name,
  category,
  species,
  scale,
  scaleUnit,
  area,
  keeper,
  deviceCode: `DEV-${id}-01`
})

/** 18 个监测单元：每类 6 个品种 */
export const UNITS = [
  // —— 畜禽养殖 ——
  U('L01', '一号育肥猪舍', 'livestock', '生猪', 572, '头', 960, '李程辉'),
  U('L02', '一号肉鸡舍', 'livestock', '肉鸡', 8600, '只', 1080, '尹俊皓'),
  U('L03', '一号蛋鸡舍', 'livestock', '蛋鸡', 7620, '只', 1080, '刘志怡'),
  U('L04', '肉牛育肥舍', 'livestock', '肉牛', 164, '头', 1200, '刘杞'),
  U('L05', '肉羊育肥舍', 'livestock', '肉羊', 320, '只', 880, '李程辉'),
  U('L06', '肉兔养殖舍', 'livestock', '肉兔', 1200, '只', 640, '刘志怡'),
  // —— 水产养殖 ——
  U('W01', '一号鱼塘', 'aquatic', '草鱼', 12000, '尾', 2200, '刘杞'),
  U('W02', '二号鱼塘', 'aquatic', '鲈鱼', 8000, '尾', 1800, '尹俊皓'),
  U('W03', '对虾养殖池', 'aquatic', '南美白对虾', 60000, '尾', 1500, '李程辉'),
  U('W04', '三号鱼塘', 'aquatic', '鲫鱼', 15000, '尾', 2000, '刘志怡'),
  U('W05', '四号鱼塘', 'aquatic', '黄颡鱼', 9000, '尾', 1600, '孔昱瑾'),
  U('W06', '河蟹养殖塘', 'aquatic', '中华绒螯蟹', 5000, '只', 1400, '陶玮'),
  // —— 设施种植 ——
  U('P01', '一号温室', 'planting', '番茄', 1200, '株', 720, '陶玮'),
  U('P02', '二号温室', 'planting', '黄瓜', 1000, '株', 720, '孔昱瑾'),
  U('P03', '三号温室', 'planting', '生菜', 2400, '株', 600, '刘志怡'),
  U('P04', '食用菌棚', 'planting', '平菇', 3000, '袋', 480, '李程辉'),
  U('P05', '草莓棚', 'planting', '草莓', 1800, '株', 640, '尹俊皓'),
  U('P06', '四号温室', 'planting', '辣椒', 1400, '株', 720, '刘杞')
]

export const UNIT_MAP = UNITS.reduce((acc, u) => ((acc[u.id] = u), acc), {})

/** 取某个监测单元配套的指标列表 */
export const metricsOf = (unitId) => CATEGORY_METRICS[UNIT_MAP[unitId].category].map((k) => METRIC_MAP[k])

/** 指标阈值展示文本 */
export const limitText = (m) => `${m.min} ~ ${m.max}${m.unit ? ' ' + m.unit : ''}`

/* ============================ 工具函数 ============================ */

/** 确定性随机数（同一 seed 每次生成的数据完全一致，保证截图与文档对得上） */
export function mulberry32(seed) {
  let a = seed >>> 0
  return function () {
    a = (a + 0x6d2b79f5) >>> 0
    let t = Math.imul(a ^ (a >>> 15), 1 | a)
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
  }
}

const round = (v, d = 1) => Number(v.toFixed(d))
const pad = (n) => String(n).padStart(2, '0')

export function fmtTime(ts) {
  const d = new Date(ts)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function fmtDay(ts) {
  const d = new Date(ts)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export function fmtShortDay(ts) {
  const d = new Date(ts)
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export function dayStart(ts) {
  const d = new Date(ts)
  d.setHours(0, 0, 0, 0)
  return d.getTime()
}

/* ============================ 时间轴 ============================ */

const NOW = Math.floor(Date.now() / STEP) * STEP
const TOTAL_POINTS = KEEP_DAYS * DAY_POINTS

export const SERIES_START = NOW - TOTAL_POINTS * STEP
export const SERIES_END = NOW
/** 时间轴覆盖“14 天前 ~ 现在”，最后一点即当前时刻 */
export const timeAxis = Array.from({ length: TOTAL_POINTS + 1 }, (_, i) => SERIES_START + i * STEP)

/* ============================ 环境数据生成 ============================ */

/**
 * 各品种的环境基线偏移：同样是温度，保育类与蛋鸡的舒适区并不相同；
 * 水产看水温与盐度，种植看土壤温湿度，因此按品种配置偏移量。
 */
const SPECIES_PROFILE = {
  生猪: { airTemp: 0.2, airHumi: -1.2, nh3: 0.6, co2: 40, dust: 0.12, light: -8 },
  肉鸡: { airTemp: 0.9, airHumi: 1.5, nh3: 2.2, co2: 180, dust: 0.4, light: -24 },
  蛋鸡: { airTemp: -0.4, airHumi: -3, nh3: 1.1, co2: 260, light: 42, dust: 0.22 },
  肉牛: { airTemp: -1.3, airHumi: -6.5, nh3: -0.9, co2: 60, dust: 0.16, light: 12 },
  肉羊: { airTemp: -0.7, airHumi: -4.2, nh3: -0.4, co2: 20, dust: 0.2, light: 18 },
  肉兔: { airTemp: 0.5, airHumi: 2.4, nh3: 1.5, co2: 120, dust: 0.08, light: -12 },
  草鱼: { waterTemp: -1.2, do: 0.6, ph: 0.15, nh3n: -0.05, no2: -0.01, turbidity: 4, salinity: -7 },
  鲈鱼: { waterTemp: 0.8, do: -0.3, ph: -0.1, nh3n: 0.04, no2: 0.008, turbidity: 2, salinity: -6.6 },
  南美白对虾: { waterTemp: 2.4, do: -0.5, ph: 0.25, nh3n: 0.06, no2: 0.02, turbidity: -5, salinity: 12 },
  鲫鱼: { waterTemp: -0.6, do: 0.3, ph: 0.05, nh3n: -0.02, turbidity: 6, salinity: -7.2 },
  黄颡鱼: { waterTemp: -0.2, do: -0.1, ph: -0.05, nh3n: 0.01, turbidity: 8, salinity: -7.1 },
  中华绒螯蟹: { waterTemp: 0.6, do: -0.2, ph: 0.2, nh3n: 0.02, turbidity: 6, salinity: -4.6 },
  番茄: { airTemp: 0.8, plantHumi: -2.4, soilTemp: 0.6, soilMoisture: -2, plantLight: 2000, co2: 120, soilPh: 0.1, ec: 0.3 },
  黄瓜: { airTemp: 0.4, plantHumi: 2, soilTemp: 0.2, soilMoisture: 3, plantLight: 1000, co2: 80, soilPh: -0.05, ec: 0.15 },
  生菜: { airTemp: -0.7, plantHumi: 1.2, soilTemp: -0.9, soilMoisture: 2, plantLight: -1200, co2: -60, soilPh: 0.05, ec: -0.4 },
  平菇: { airTemp: -2.6, plantHumi: 6, soilTemp: -1.6, soilMoisture: 5, plantLight: -3000, co2: 400, soilPh: -0.25, ec: -0.6 },
  草莓: { airTemp: -0.2, plantHumi: -1.2, soilTemp: 0.2, soilMoisture: -1, plantLight: 800, co2: 60, soilPh: 0.02, ec: 0.2 },
  辣椒: { airTemp: 1.3, plantHumi: -3.2, soilTemp: 0.8, soilMoisture: -3, plantLight: 1500, co2: 60, soilPh: 0.15, ec: 0.25 }
}

const P = (species) => SPECIES_PROFILE[species] || {}

/** 各指标的日内基线：温度午后最高，氨气/二氧化碳/溶解氧在凌晨最差 */
function baseValue(key, hour, p) {
  const w = ((hour - 9) / 24) * 2 * Math.PI
  const wc = ((hour - 6) / 24) * 2 * Math.PI
  switch (key) {
    case 'airTemp':
      return 23.6 + (p.airTemp || 0) + 3.05 * Math.sin(w)
    case 'airHumi':
      return 62 + (p.airHumi || 0) - 7.5 * Math.sin(w)
    case 'nh3':
      return 8.6 + (p.nh3 || 0) + 4.6 * Math.cos(wc)
    case 'co2':
      return 720 + (p.co2 || 0) + 330 * Math.cos(wc)
    case 'h2s':
      return 1.0 + (p.h2s || 0) + 0.6 * Math.cos(wc)
    case 'dust':
      return 0.55 + (p.dust || 0) + 0.32 * Math.cos(wc)
    case 'light': {
      const day = hour >= 6 && hour <= 18 ? 300 * Math.sin(((hour - 6) / 12) * Math.PI) : 0
      const night = hour >= 19 && hour <= 21 ? 40 : 0
      return Math.max(0, day) + (p.light || 0) * 0.4 + night
    }
    case 'waterTemp':
      return 15.5 + (p.waterTemp || 0) + 2.4 * Math.sin(((hour - 11) / 24) * 2 * Math.PI)
    case 'do':
      return 7.9 + (p.do || 0) - 2.1 * Math.cos(wc)
    case 'ph':
      return 7.55 + (p.ph || 0) + 0.3 * Math.sin(((hour - 10) / 24) * 2 * Math.PI)
    case 'nh3n':
      return 0.16 + (p.nh3n || 0) + 0.1 * Math.cos(wc)
    case 'no2':
      return 0.045 + (p.no2 || 0) + 0.022 * Math.cos(wc)
    case 'turbidity':
      return 16 + (p.turbidity || 0) + 5 * Math.sin(w)
    case 'salinity':
      return 8 + (p.salinity || 0) + 3.4 * Math.sin(w)
    case 'plantHumi':
      return 72 + (p.plantHumi || 0) - 8 * Math.sin(w)
    case 'soilTemp':
      return 19.5 + (p.soilTemp || 0) + 2.2 * Math.sin(((hour - 8) / 24) * 2 * Math.PI)
    case 'soilMoisture':
      return 63 + (p.soilMoisture || 0) - 6 * Math.sin(w)
    case 'plantLight': {
      const day = hour >= 7 && hour <= 17 ? 30000 * Math.sin(((hour - 7) / 10) * Math.PI) : 0
      return Math.max(0, day) + (p.plantLight || 0)
    }
    case 'soilPh':
      return 6.75 + (p.soilPh || 0) + 0.18 * Math.sin(w)
    case 'ec':
      return 2.2 + (p.ec || 0) + 0.35 * Math.sin(w)
    default:
      return 0
  }
}

/** 人为植入的异常时段（起始小时，配合各单元错峰） */
const ANOMALY = {
  airTemp: { hours: [13], days: [0, 2, 4, 6] },
  airHumi: { hours: [8], days: [1, 5] },
  nh3: { hours: [4], days: [0, 1, 3, 5] },
  co2: { hours: [5], days: [2, 4, 6] },
  h2s: { hours: [22], days: [3, 6] },
  dust: { hours: [7], days: [2, 5] },
  light: { hours: [11], days: [0, 3] },
  waterTemp: { hours: [14], days: [1, 3, 6] },
  do: { hours: [4], days: [0, 2, 5] },
  ph: { hours: [13], days: [2, 5] },
  nh3n: { hours: [18], days: [1, 4] },
  no2: { hours: [20], days: [0, 3, 6] },
  turbidity: { hours: [10], days: [2, 4] },
  salinity: { hours: [9], days: [1, 5] },
  plantHumi: { hours: [9], days: [0, 4] },
  soilTemp: { hours: [12], days: [2, 6] },
  soilMoisture: { hours: [11], days: [1, 3] },
  plantLight: { hours: [12], days: [0, 3, 5] },
  soilPh: { hours: [15], days: [2, 6] },
  ec: { hours: [16], days: [1, 4] }
}

/** 周期为 7 天的缓慢波动幅度，使“近 7 日”与上一周期存在可观察的环比差异 */
const WAVE = {
  airTemp: 0.45,
  airHumi: -2.2,
  nh3: 1.1,
  co2: 45,
  h2s: 0.12,
  dust: 0.06,
  light: 8,
  waterTemp: 0.4,
  do: -0.25,
  ph: -0.04,
  nh3n: 0.02,
  no2: 0.004,
  turbidity: 1.6,
  salinity: 0.5,
  plantHumi: -2.4,
  soilTemp: 0.35,
  soilMoisture: -2,
  plantLight: 1500,
  soilPh: -0.04,
  ec: 0.08
}

/** 判断当前小时是否落在以 startH 起始、长度为 len 小时的窗口内 */
function inHourWindow(hour, startH, len) {
  const h = Math.floor(hour)
  for (let k = 0; k < len; k++) {
    if ((startH + k) % 24 === h) return true
  }
  return false
}

/** 逐单元逐指标生成 14 天曲线：{ [unitId]: { [metricKey]: [{t, v}] } } */
export const series = (() => {
  const out = {}
  UNITS.forEach((unit, ui) => {
    out[unit.id] = {}
    const keys = CATEGORY_METRICS[unit.category]
    const p = P(unit.species)
    keys.forEach((key, mi) => {
      const m = METRIC_MAP[key]
      const rand = mulberry32(20261205 + ui * 977 + mi * 131)
      const span = m.max - m.min
      const shiftDay = ui % 3
      const shiftHour = ui * 2
      const len = 3 + ((ui + mi) % 3)
      const severity = ui % 5 === 2 ? 1.5 : ui % 2 ? 0.82 : 1.02
      const a = ANOMALY[key]
      const vals = []
      const flags = []

      timeAxis.forEach((t, i) => {
        const d = new Date(t)
        const hour = d.getHours() + d.getMinutes() / 60
        const cycleDay = Math.floor(i / DAY_POINTS) % 7
        let v = baseValue(key, hour, p)
        v += (rand() - 0.5) * span * 0.045
        v += Math.sin((Math.floor(i / DAY_POINTS) / 7) * Math.PI * 2) * (WAVE[key] || 0)
        vals.push(v)
        flags.push(!!a && a.days.includes((cycleDay + shiftDay) % 7) && inHourWindow(hour, (a.hours[0] + shiftHour) % 24, len))
      })

      // 在异常时段内叠加一段平滑隆起（而不是抬成一条水平线）：
      // 曲线在隆起的中段越过阈值，更接近真实传感器的变化形态
      let start = -1
      for (let i = 0; i <= vals.length; i++) {
        if (flags[i] && start < 0) start = i
        if (start >= 0 && (!flags[i] || i === vals.length)) {
          const end = i - 1
          const n = end - start + 1
          const over = span * (0.085 + rand() * 0.15) * severity
          const target = m.dir === 'low' ? m.min - over : m.max + over
          for (let k = 0; k < n; k++) {
            const w = n > 1 ? Math.sin((Math.PI * k) / (n - 1)) : 1
            const cur = vals[start + k]
            const extreme = m.dir === 'low' ? Math.min(target, cur) : Math.max(target, cur)
            vals[start + k] = cur + (extreme - cur) * w
          }
          start = -1
        }
      }

      out[unit.id][key] = vals.map((v, i) => ({
        t: timeAxis[i],
        v: round(Math.min(m.range[1], Math.max(m.range[0], v)), m.decimals)
      }))
    })
  })
  return out
})()

/* ============================ 明细记录 ============================ */

const isOver = (m, v) => (m.dir === 'low' ? v < m.min : v > m.max)

/** 展平后的全部采集明细，按时间倒序 */
export const ALL_RECORDS = (() => {
  const list = []
  UNITS.forEach((unit) => {
    const cat = CATEGORY_MAP[unit.category]
    Object.entries(series[unit.id]).forEach(([key, pts]) => {
      const m = METRIC_MAP[key]
      pts.forEach((pt, idx) => {
        list.push({
          id: `${unit.id}-${key}-${idx}`,
          t: pt.t,
          time: fmtTime(pt.t),
          unitId: unit.id,
          unitName: unit.name,
          category: unit.category,
          categoryName: cat.name,
          species: unit.species,
          device: unit.deviceCode,
          metric: key,
          metricName: m.name,
          measure: m.unit,
          value: pt.v,
          limit: `${m.min} ~ ${m.max}`,
          status: isOver(m, pt.v) ? 'over' : 'normal'
        })
      })
    })
  })
  return list.sort((a, b) => b.t - a.t)
})()

/**
 * 环境数据查询（对应 数据查询导出模块 的查询接口）
 * @param {{unitIds?:string[], metrics?:string[], category?:string, from?:number, to?:number, gran?:number}} q
 */
export function queryRecords(q = {}) {
  const { unitIds, metrics, category, from, to, gran = 0 } = q
  let rows = ALL_RECORDS.filter((r) => {
    if (category && r.category !== category) return false
    if (unitIds?.length && !unitIds.includes(r.unitId)) return false
    if (metrics?.length && !metrics.includes(r.metric)) return false
    if (from && r.t < from) return false
    if (to && r.t > to) return false
    return true
  })

  if (gran > STEP) {
    const buckets = new Map()
    rows.forEach((r) => {
      const key = `${r.unitId}|${r.metric}|${Math.floor(r.t / gran)}`
      const b = buckets.get(key)
      if (b) {
        b.sum += r.value
        b.n += 1
        b.over += r.status === 'over' ? 1 : 0
        b.start = Math.min(b.start, r.t)
      } else {
        buckets.set(key, { ...r, sum: r.value, n: 1, over: r.status === 'over' ? 1 : 0, start: r.t })
      }
    })
    rows = [...buckets.values()]
      .map((b) => {
        const m = METRIC_MAP[b.metric]
        const value = round(b.sum / b.n, m.decimals)
        return {
          ...b,
          id: `agg-${b.unitId}-${b.metric}-${b.start}`,
          t: b.start,
          time: fmtTime(b.start),
          value,
          raw: b.n,
          status: isOver(m, value) ? 'over' : 'normal'
        }
      })
      .sort((a, b) => b.t - a.t)
  }
  return rows
}

/* ============================ 统计工具 ============================ */

/** 对一组记录做描述性统计 */
export function describe(rows, metricKey) {
  if (!rows.length) return { count: 0, avg: 0, max: 0, min: 0, over: 0, rate: 0 }
  const m = METRIC_MAP[metricKey]
  let sum = 0
  let max = -Infinity
  let min = Infinity
  let over = 0
  rows.forEach((r) => {
    sum += r.value
    if (r.value > max) max = r.value
    if (r.value < min) min = r.value
    if (m && isOver(m, r.value)) over += 1
  })
  return {
    count: rows.length,
    avg: round(sum / rows.length, m?.decimals ?? 1),
    max: round(max, m?.decimals ?? 1),
    min: round(min, m?.decimals ?? 1),
    over,
    rate: round((1 - over / rows.length) * 100, 2)
  }
}

/** 达标率：统计周期内指标落在阈值区间内的时间占比 */
export function passRate(points, m) {
  if (!points.length) return 0
  let ok = 0
  points.forEach((p) => {
    if (!isOver(m, p.v)) ok += 1
  })
  return round((ok / points.length) * 100, 2)
}

/** 环比（与上一个同长度周期比较） */
export function ringRatio(cur, prev) {
  if (!prev) return null
  const d = ((cur - prev) / prev) * 100
  return { value: round(d, 2), up: d >= 0 }
}

/* ============================ 告警等级 / 状态 ============================ */

/** 告警等级定义（一级最高） */
export const LEVELS = [
  { key: 3, name: '一级告警', short: '一级', color: '#f0433c', tag: 'danger' },
  { key: 2, name: '二级预警', short: '二级', color: '#f5a524', tag: 'warning' },
  { key: 1, name: '三级提示', short: '三级', color: '#2f7fe0', tag: 'primary' }
]
export const LEVEL_MAP = LEVELS.reduce((acc, l) => ((acc[l.key] = l), acc), {})

/** 告警处置状态 */
export const ALARM_STATUS = ['待处理', '处理中', '已解决', '已归档', '误报']

/* ============================ 告警数据 ============================ */

const HANDLERS = ['孔昱瑾', '陶玮', '李程辉', '尹俊皓', '刘杞', '刘志怡']

const REMARKS = {
  airTemp: ['已开启纵向通风风机并启动湿帘降温，40 分钟后舍温回落至 26.4℃', '阳光直射导致升温，已加挂遮阳网并调整通风时长，恢复正常', '切换夜间通风模式，温度稳定在 25℃ 左右'],
  airHumi: ['湿度过高，已增加通风换气次数，湿度降至 71%RH', '冲洗地面后湿度过高，暂停冲洗并加强通风', '阴雨天气返潮，已开启除湿设备'],
  nh3: ['清理粪污并喷洒除氨剂，30 分钟后浓度回落至 11.6ppm', '凌晨通风不足导致浓度升高，已调整风机启停策略', '误报：传感器探头受粉尘覆盖，已清洁并重新校准'],
  co2: ['夜间密闭保温导致浓度累积，已调整最小通风量，降至 1100ppm', '增加换气次数后浓度回落，处置完成', '进风口被遮挡，清理后浓度恢复正常'],
  h2s: ['硫化氢浓度短时超标，已加强排风并冲洗地沟，复测 1.8ppm', '误报：探头在冲洗作业中进水，已更换传感器'],
  dust: ['舍内粉尘偏高，已开启除尘设备并调整饲料投喂方式', '更换垫料后粉尘下降，恢复正常'],
  light: ['白天光照过强，已展开遮阳帘，光照降至 260lx', '补光灯未按时关闭，已调整定时策略', '误报：探头被遮挡，已清理'],
  waterTemp: ['午后水温偏高，已开启增氧机搅水降温并加大换水量', '加深水位后水温回落至 21℃ 以内', '误报：探头被水草缠绕，已清理'],
  do: ['溶解氧低于 5mg/L，已立即开启增氧机并停止投饵', '凌晨缺氧，已加开增氧机 2 小时，复测 6.2mg/L', '暴雨后水体分层，已开启增氧并换水三分之一'],
  ph: ['pH 偏高，已泼洒调水剂并减少藻类繁殖', '换水后 pH 回落至 7.6，恢复正常'],
  nh3n: ['氨氮超标，已换水 20% 并投放硝化细菌', '减少投饵量并开启增氧，氨氮降至 0.21mg/L'],
  no2: ['亚硝酸盐偏高，已投放碳源调节碳氮比', '加大换水量后指标回落至 0.05mg/L'],
  turbidity: ['浊度偏高，已暂停投饵并开启沉淀循环', '雨后泥水进入塘口，已加装过滤网'],
  salinity: ['盐度短时偏高，已加入淡水稀释，复测 12.5‰', '误报：探头结晶干扰，已清洗标定'],
  plantHumi: ['棚内湿度过高，已开启卷帘通风 30 分钟', '灌溉后湿度骤升，已缩短灌溉时长', '阴雨天棚内返潮，已启动除湿'],
  soilTemp: ['土壤温度偏高，已加大通风并适当遮阳', '中午地温过高，已开启滴灌降温'],
  soilMoisture: ['土壤水分不足，已启动滴灌 20 分钟', '基质含水率过低，已人工补水并检查滴头', '误报：墒情探头松动，已重新埋设'],
  plantLight: ['棚内光照过强，已展开遮阳网', '午后强光灼伤叶片风险，已启动外遮阳', '误报：传感器被棚膜反光干扰，已调整安装角度'],
  soilPh: ['土壤 pH 偏低，已施用石灰调节', '基质酸化，已更换部分基质并调酸'],
  ec: ['EC 值偏高，已淋洗基质并降低肥料浓度', '营养液浓度过高，已补充清水稀释']
}

function pickLevel(m, value) {
  const span = m.max - m.min
  const over = m.dir === 'low' ? m.min - value : value - m.max
  const ratio = over / span
  if (ratio > 0.21) return 3
  if (ratio > 0.12) return 2
  return 1
}

export const alarms = (() => {
  const list = []
  let seq = 0
  UNITS.forEach((unit, ui) => {
    const cat = CATEGORY_MAP[unit.category]
    Object.entries(series[unit.id]).forEach(([key, pts], mi) => {
      const m = METRIC_MAP[key]
      let run = []
      const flush = () => {
        if (run.length >= 3) {
          const peak = m.dir === 'low' ? run.reduce((a, b) => (b.v < a.v ? b : a), run[0]) : run.reduce((a, b) => (b.v > a.v ? b : a), run[0])
          const level = pickLevel(m, peak.v)
          const startT = run[0].t
          const ageH = (NOW - startT) / 3600000
          const rand = mulberry32(9001 + seq * 37)
          let status
          if (ageH < 5) status = rand() < 0.62 ? '待处理' : '处理中'
          else if (ageH < 26) status = rand() < 0.35 ? '已解决' : rand() < 0.6 ? '处理中' : '待处理'
          else status = rand() < 0.12 ? '误报' : rand() < 0.7 ? '已归档' : '已解决'
          const handled = status !== '待处理'
          const duration = handled ? Math.round(12 + rand() * 320) : null
          const pool = REMARKS[key] || ['已处置完成']
          const remark = status === '误报' ? pool[pool.length - 1] : handled ? pool[Math.floor(rand() * Math.max(1, pool.length - 1))] : ''
          seq += 1
          list.push({
            id: `AL${fmtDay(startT).replace(/-/g, '')}${String(seq).padStart(4, '0')}`,
            t: startT,
            time: fmtTime(startT),
            endTime: fmtTime(run[run.length - 1].t),
            unitId: unit.id,
            unitName: unit.name,
            category: unit.category,
            categoryName: cat.name,
            species: unit.species,
            metric: key,
            metricName: m.name,
            measure: m.unit,
            level,
            levelName: LEVEL_MAP[level].name,
            value: peak.v,
            threshold: m.dir === 'low' ? m.min : m.max,
            dir: m.dir,
            handleMin: (run.length - 1) * (STEP / 60000),
            status,
            handler: handled ? HANDLERS[(ui + level + mi) % HANDLERS.length] : '—',
            duration,
            remark,
            source: '自动判定'
          })
        }
        run = []
      }
      pts.forEach((pt) => {
        if (isOver(m, pt.v)) run.push(pt)
        else flush()
      })
      flush()
    })
  })
  // 告警分析页面统一按“近 7 日”口径统计，与界面标注保持一致
  const since = NOW - 7 * 86400000
  return list.filter((a) => a.t >= since).sort((a, b) => b.t - a.t)
})()

/** 告警统计：按维度聚合，供告警统计分析模块调用 */
export function alarmStats(list = alarms) {
  const total = list.length
  const closed = list.filter((a) => ['已解决', '已归档'].includes(a.status)).length
  const pending = list.filter((a) => a.status === '待处理').length
  const handling = list.filter((a) => a.status === '处理中').length
  const falseAlarm = list.filter((a) => a.status === '误报').length
  const handled = list.filter((a) => a.duration != null)
  const avgDuration = handled.length ? round(handled.reduce((s, a) => s + a.duration, 0) / handled.length, 0) : 0
  const byLevel = LEVELS.map((l) => ({ ...l, count: list.filter((a) => a.level === l.key).length }))
  const byCategory = CATEGORIES.map((c) => ({ ...c, count: list.filter((a) => a.category === c.key).length }))
  const byMetric = METRICS.map((m) => ({ ...m, count: list.filter((a) => a.metric === m.key).length }))
    .filter((m) => m.count > 0)
    .sort((a, b) => b.count - a.count)
  const byUnit = UNITS.map((u) => ({ ...u, count: list.filter((a) => a.unitId === u.id).length })).sort((a, b) => b.count - a.count)
  const byStatus = ALARM_STATUS.map((s) => ({ name: s, count: list.filter((a) => a.status === s).length }))
  return {
    total,
    closed,
    pending,
    handling,
    falseAlarm,
    avgDuration,
    closeRate: total ? round((closed / total) * 100, 1) : 0,
    byLevel,
    byCategory,
    byMetric,
    byUnit,
    byStatus
  }
}

/** 近 N 天的告警按“日期 × 等级”堆叠的序列 */
export function alarmTrend(days = 7, list = alarms) {
  const today = dayStart(NOW)
  const buckets = []
  for (let i = days - 1; i >= 0; i--) {
    const start = today - i * 86400000
    buckets.push({ date: fmtShortDay(start), start, end: start + 86400000, l1: 0, l2: 0, l3: 0, total: 0 })
  }
  list.forEach((a) => {
    const b = buckets.find((x) => a.t >= x.start && a.t < x.end)
    if (b) {
      b[`l${a.level}`] += 1
      b.total += 1
    }
  })
  return buckets
}

/* ============================ 能耗数据 ============================ */

export const ENERGY_PRICE = { kwh: 0.68, water: 4.2 }

/** 各分类的能耗分项（列名随分类变化） */
export const ENERGY_ITEMS = {
  livestock: [
    { key: 'e1', name: '通风风机', color: '#2f7fe0' },
    { key: 'e2', name: '湿帘降温', color: '#00b8d9' },
    { key: 'e3', name: '供暖设备', color: '#f5a524' },
    { key: 'e4', name: '照明补光', color: '#8b5cf6' }
  ],
  aquatic: [
    { key: 'e1', name: '增氧机', color: '#2f7fe0' },
    { key: 'e2', name: '循环水泵', color: '#00b8d9' },
    { key: 'e3', name: '投饵机', color: '#f5a524' },
    { key: 'e4', name: '塘口照明', color: '#8b5cf6' }
  ],
  planting: [
    { key: 'e1', name: '卷帘通风', color: '#2f7fe0' },
    { key: 'e2', name: '补光灯', color: '#00b8d9' },
    { key: 'e3', name: '加温设备', color: '#f5a524' },
    { key: 'e4', name: '灌溉水泵', color: '#8b5cf6' }
  ]
}

/**
 * 能耗台账：按“日期 × 单元”记录四项分能耗与用水，
 * 单价按 0.68 元/度、4.2 元/立方米折算。
 */
export const energy = (() => {
  const rows = []
  const today = dayStart(NOW)
  for (let d = 13; d >= 0; d--) {
    const day = today - d * 86400000
    UNITS.forEach((unit, ui) => {
      const rand = mulberry32(7100 + d * 53 + ui * 17)
      const season = 1 + (13 - d) * 0.004
      let e1, e2, e3, e4, water
      if (unit.category === 'aquatic') {
        e1 = round((34 + rand() * 16) * season, 1)
        e2 = round(18 + rand() * 10, 1)
        e3 = round(4 + rand() * 3, 1)
        e4 = round(3 + rand() * 2, 1)
        water = round(120 + ui * 8 + rand() * 40, 1)
      } else if (unit.category === 'planting') {
        e1 = round(6 + rand() * 4, 1)
        e2 = round((unit.species === '平菇' ? 4 : 16) + rand() * 8, 1)
        e3 = round((unit.species === '草莓' ? 22 : 12) + rand() * 8, 1)
        e4 = round(8 + rand() * 5, 1)
        water = round(18 + ui * 1.6 + rand() * 8, 1)
      } else {
        e1 = round((26 + rand() * 10) * season, 1)
        e2 = round((unit.species === '生猪' ? 14 : 8) + rand() * 7, 1)
        e3 = round((unit.species === '肉鸡' ? 26 : unit.species === '肉牛' ? 10 : 14) + rand() * 6, 1)
        e4 = round(6 + rand() * 4, 1)
        water = round(6 + ui * 0.9 + rand() * 4.2, 1)
      }
      const electric = round(e1 + e2 + e3 + e4, 1)
      rows.push({
        date: fmtDay(day),
        day,
        unitId: unit.id,
        unitName: unit.name,
        category: unit.category,
        species: unit.species,
        e1,
        e2,
        e3,
        e4,
        electric,
        water,
        cost: round(electric * ENERGY_PRICE.kwh + water * ENERGY_PRICE.water, 2),
        perHead: round(electric / Math.max(1, unit.scale / 100), 2)
      })
    })
  }
  return rows
})()

/** 最近 N 天能耗汇总（按日期），可按分类过滤 */
export function energyByDay(days = 7, category = '') {
  const today = dayStart(NOW)
  const list = []
  for (let i = days - 1; i >= 0; i--) {
    const day = today - i * 86400000
    const rows = energy.filter((r) => r.day === day && (!category || r.category === category))
    list.push({
      date: fmtShortDay(day),
      day,
      e1: round(rows.reduce((s, r) => s + r.e1, 0), 1),
      e2: round(rows.reduce((s, r) => s + r.e2, 0), 1),
      e3: round(rows.reduce((s, r) => s + r.e3, 0), 1),
      e4: round(rows.reduce((s, r) => s + r.e4, 0), 1),
      electric: round(rows.reduce((s, r) => s + r.electric, 0), 1),
      water: round(rows.reduce((s, r) => s + r.water, 0), 1),
      cost: round(rows.reduce((s, r) => s + r.cost, 0), 2)
    })
  }
  return list
}

/** 最近 N 天 × 单元的能耗明细，可按分类过滤 */
export function energyByUnit(days = 7, category = '') {
  const today = dayStart(NOW)
  const from = today - (days - 1) * 86400000
  return UNITS.filter((u) => !category || u.category === category).map((unit) => {
    const rows = energy.filter((r) => r.unitId === unit.id && r.day >= from)
    const prev = energy.filter((r) => r.unitId === unit.id && r.day < from)
    const electric = round(rows.reduce((s, r) => s + r.electric, 0), 1)
    const prevElectric = round(prev.reduce((s, r) => s + r.electric, 0), 1)
    return {
      ...unit,
      e1: round(rows.reduce((s, r) => s + r.e1, 0), 1),
      e2: round(rows.reduce((s, r) => s + r.e2, 0), 1),
      e3: round(rows.reduce((s, r) => s + r.e3, 0), 1),
      e4: round(rows.reduce((s, r) => s + r.e4, 0), 1),
      electric,
      water: round(rows.reduce((s, r) => s + r.water, 0), 1),
      cost: round(rows.reduce((s, r) => s + r.cost, 0), 2),
      perHead: round(electric / Math.max(1, unit.scale / 100), 2),
      chain: ringRatio(electric, prevElectric)
    }
  })
}

/* ============================ 概览指标 ============================ */

export function overviewKpi() {
  const today = dayStart(NOW)
  const todayRecords = ALL_RECORDS.filter((r) => r.t >= today)
  const todayAlarms = alarms.filter((a) => a.t >= today)
  const totalOk = ALL_RECORDS.filter((r) => r.status === 'normal').length
  return {
    deviceCount: FARM.deviceCount,
    onlineDevice: FARM.onlineDevice,
    todayRecords: todayRecords.length,
    todayAlarms: todayAlarms.length,
    pendingAlarms: alarms.filter((a) => a.status === '待处理').length,
    passRate: round((totalOk / ALL_RECORDS.length) * 100, 2),
    reportCount: 28,
    exportCount: 156
  }
}

/** 各分类的当日汇总（概览页分类卡片使用） */
export function categorySummary() {
  const today = dayStart(NOW)
  return CATEGORIES.map((cat) => {
    const units = UNITS.filter((u) => u.category === cat.key)
    const records = ALL_RECORDS.filter((r) => r.category === cat.key && r.t >= today)
    const week = ALL_RECORDS.filter((r) => r.category === cat.key && r.t >= today - 7 * 86400000)
    const ok = week.filter((r) => r.status === 'normal').length
    const catAlarms = alarms.filter((a) => a.category === cat.key)
    return {
      ...cat,
      unitCount: units.length,
      metricCount: CATEGORY_METRICS[cat.key].length,
      sensorText: CATEGORY_SENSORS[cat.key],
      scale: units.reduce((s, u) => s + u.scale, 0),
      todayRecords: records.length,
      passRate: week.length ? round((ok / week.length) * 100, 2) : 0,
      weekAlarms: catAlarms.length,
      pending: catAlarms.filter((a) => a.status === '待处理').length
    }
  })
}
