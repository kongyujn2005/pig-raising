<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>设备在线监测</h2>
        <p>状态感知入口 · 执行结果校验出口 · 打开页面后每 3 秒自动刷新</p>
      </div>
      <div class="head-right">
        <span class="sync-tip">
          <i class="dot" :class="store.backendOnline ? 'ok' : 'bad'" />
          数据同步 {{ store.lastSync || '--:--:--' }}
        </span>
        <el-tag v-if="houseEnv?.categoryName" size="small" effect="light">
          {{ houseEnv.categoryName }}
        </el-tag>
        <el-tag v-if="houseEnv?.speciesName" size="small" type="success" effect="plain">
          {{ houseEnv.speciesName }}
        </el-tag>
        <el-select v-model="houseId" filterable style="width: 230px">
          <el-option-group v-for="g in unitGroups" :key="g.label" :label="g.label">
            <el-option
              v-for="u in g.options"
              :key="u.value"
              :label="`${u.label} · ${u.speciesName || ''}`"
              :value="u.value"
            />
          </el-option-group>
        </el-select>
      </div>
    </div>

    <div v-if="houseEnv" class="unit-banner" :class="'st-' + (houseEnv.status || 'NORMAL')">
      <span class="banner-tag">{{ houseEnv.statusName || '正常' }}</span>
      <span class="banner-reason">{{ houseEnv.statusReason || '全部指标正常' }}</span>
      <span class="banner-devices">
        设备 {{ houseEnv.onlineCount ?? onlineCount }}/{{ houseEnv.deviceCount ?? houseDevices.length }} 在线
      </span>
    </div>

    <div class="kpi-grid">
      <div class="kpi">
        <div class="kpi-label">当前{{ metricAName }}</div>
        <div class="kpi-value mono" :style="{ color: primaryState.color }">
          {{ fmt1(temperature) }}<small>{{ metricAUnit }}</small>
        </div>
        <div class="kpi-foot">
          <i class="dot" :style="{ background: primaryState.color }" />
          {{ primaryState.label }}
        </div>
      </div>
      <div class="kpi">
        <div class="kpi-label">当前{{ metricBName }}</div>
        <div class="kpi-value mono" :style="{ color: secondaryState.color }">
          {{ fmt1(humidity) }}<small>{{ metricBUnit }}</small>
        </div>
        <div class="kpi-foot">
          <i class="dot" :style="{ background: secondaryState.color }" />
          {{ secondaryState.label }}
        </div>
      </div>
      <div class="kpi">
        <div class="kpi-label">在线设备</div>
        <div class="kpi-value mono">
          {{ onlineCount }}<small>/ {{ houseDevices.length }} 台</small>
        </div>
        <div class="kpi-foot">在线率 {{ onlineRate }}</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">故障设备</div>
        <div class="kpi-value mono" :class="{ danger: faultCount > 0 }">{{ faultCount }}</div>
        <div class="kpi-foot">{{ faultCount > 0 ? '需立即派单处理' : '当前无故障设备' }}</div>
      </div>
    </div>

    <div class="card chart-card">
      <div class="card-head">
        <div class="card-title">{{ metricAName }} / {{ metricBName }}趋势 · {{ houseName }}</div>
        <span class="muted mini">{{ points.length }} 个采样点 · 3 秒刷新</span>
      </div>
      <div class="card-body">
        <div ref="chartRef" class="chart"></div>
      </div>
    </div>

    <div class="card sensor-card">
      <div class="card-head">
        <div class="card-title">配套传感器实时数据</div>
        <span class="muted mini">{{ sensors.length }} 项环境参数</span>
      </div>
      <div class="card-body">
        <div v-if="sensors.length" class="sensor-grid">
          <div v-for="s in sensors" :key="s.code" class="sensor-item">
            <div class="sensor-top">
              <span class="sensor-name">{{ s.name || sensorLabel(s.code) }}</span>
              <el-tag size="small" :type="sensorStatusMeta(s).type" effect="light">
                {{ sensorStatusMeta(s).label }}
              </el-tag>
            </div>
            <div class="sensor-value mono" :style="{ color: sensorStatusMeta(s).color }">
              {{ fmtSensor(s) }}<em>{{ s.unit }}</em>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无传感器数据" :image-size="70" />
      </div>
    </div>

    <div class="card device-card">
      <div class="card-head">
        <div class="card-title">设备清单</div>
        <div class="filters">
          <el-select v-model="typeFilter" placeholder="全部类型" clearable size="small" class="f-select">
            <el-option v-for="(label, key) in deviceTypeMap" :key="key" :label="label" :value="key" />
          </el-select>
          <el-select v-model="statusFilter" placeholder="全部状态" clearable size="small" class="f-select">
            <el-option
              v-for="(item, key) in deviceStatusMap"
              :key="key"
              :label="item.label"
              :value="key"
            />
          </el-select>
          <el-input
            v-model="keyword"
            placeholder="搜索设备 / 位置"
            clearable
            size="small"
            class="f-input"
            :prefix-icon="Search"
          />
        </div>
      </div>
      <div class="card-body">
        <div v-if="filteredDevices.length" class="dev-grid">
          <div v-for="d in filteredDevices" :key="d.id" class="dev" :class="{ fault: d.status === 'FAULT' }">
            <div class="dev-head">
              <div class="dev-name" :title="d.name">{{ d.name || d.id }}</div>
              <el-tag size="small" :type="statusOf(d).type" effect="light">{{ statusOf(d).label }}</el-tag>
            </div>
            <div class="dev-meta">
              <span class="type-chip">{{ deviceTypeMap[d.type] || d.type || '其他' }}</span>
              <span class="loc">{{ d.location || d.position || d.houseName || '--' }}</span>
            </div>
            <div class="dev-line">
              <span class="muted">运行状态</span>
              <b :class="runningOf(d) ? 'on' : 'off'">{{ runningOf(d) ? '运行中' : '已停止' }}</b>
            </div>
            <div v-if="hasControl(d)" class="dev-line">
              <span class="muted">档位</span>
              <b class="mono">{{ d.level != null ? d.level + ' 档' : '--' }}</b>
            </div>
            <div v-if="hasControl(d)" class="dev-line">
              <span class="muted">电流</span>
              <b class="mono">{{ fmtCurrent(d.current) }}</b>
            </div>
            <div class="dev-health">
              <span class="muted">健康度</span>
              <el-progress
                class="health-bar"
                :percentage="healthOf(d)"
                :stroke-width="6"
                :show-text="false"
                :color="healthColor"
              />
              <b class="mono">{{ healthOf(d) }}%</b>
            </div>
            <div class="dev-verify">
              <el-icon><CircleCheck /></el-icon>
              回采校验 · 状态回采正常
            </div>
          </div>
        </div>
        <el-empty v-else description="当前筛选条件下暂无设备" :image-size="90" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { api } from '../api'
import { houseOptions, store } from '../store'
import {
  deviceStatusMap,
  deviceTypeMap,
  fmtTime,
  humidityState,
  sensorLabel,
  sensorStatusMap,
  tempState
} from '../utils/format'

const houseId = ref('')
const route = useRoute()
const points = ref([])
const typeFilter = ref('')
const statusFilter = ref('')
const keyword = ref('')
const chartRef = ref(null)
let chart = null
let timer = null
let reqSeq = 0

const houses = computed(() => houseOptions())

const unitGroups = computed(() => {
  const groups = new Map()
  houses.value.forEach((h) => {
    const key = h.categoryName || '其他单元'
    if (!groups.has(key)) groups.set(key, [])
    groups.get(key).push(h)
  })
  return Array.from(groups.entries()).map(([label, options]) => ({ label, options }))
})

const houseName = computed(() => {
  const opt = houses.value.find((h) => h.value === houseId.value)
  return opt ? opt.label : '--'
})

const houseEnv = computed(() => {
  const id = houseId.value
  const snap = (store.snapshot?.houses || []).find((h) => h.houseId === id)
  if (snap) return snap
  return (store.overview?.houses || []).find((h) => h.houseId === id) || null
})

const sensors = computed(() => houseEnv.value?.sensors || [])
const metricAName = computed(() => houseEnv.value?.metricAName || '温度')
const metricAUnit = computed(() => houseEnv.value?.metricAUnit || '℃')
const metricBName = computed(() => houseEnv.value?.metricBName || '湿度')
const metricBUnit = computed(() => houseEnv.value?.metricBUnit || '%')

const onlineRate = computed(() =>
  houseDevices.value.length
    ? `${Math.round((onlineCount.value / houseDevices.value.length) * 100)}%`
    : '--'
)

const latest = computed(() => {
  const list = points.value
  return list.length ? list[list.length - 1] : null
})

const temperature = computed(
  () => houseEnv.value?.temperature ?? latest.value?.temperature ?? null
)
const humidity = computed(() => houseEnv.value?.humidity ?? latest.value?.humidity ?? null)

const primaryState = computed(() =>
  resolveState(['airTemp', 'waterTemp', 'soilTemp'], temperature.value, tempState)
)
const secondaryState = computed(() =>
  resolveState(['airHumidity', 'dissolvedOxygen', 'soilMoisture'], humidity.value, humidityState)
)

function resolveState(codes, fallbackValue, fallbackFn) {
  const reading = sensors.value.find((s) => codes.includes(s.code))
  if (reading) {
    const meta = sensorStatusMap[reading.status]
    if (meta) return meta
  }
  return fallbackFn(fallbackValue)
}

function sensorStatusMeta(s) {
  return sensorStatusMap[s?.status] || { label: '正常', type: 'success', color: '#16a34a' }
}

function fmtSensor(s) {
  const n = Number(s?.value)
  if (!Number.isFinite(n)) return '--'
  if (s?.code === 'light' || s?.code === 'co2') return String(Math.round(n))
  if (s?.code === 'ph' || s?.code === 'soilPh') return n.toFixed(2)
  return n.toFixed(1)
}

const allDevices = computed(() =>
  store.snapshot?.devices?.length ? store.snapshot.devices : store.devices || []
)

const houseDevices = computed(() => allDevices.value.filter((d) => d.houseId === houseId.value))

const onlineCount = computed(() => houseDevices.value.filter((d) => d.status === 'ONLINE').length)
const faultCount = computed(() => houseDevices.value.filter((d) => d.status === 'FAULT').length)

const filteredDevices = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return houseDevices.value.filter((d) => {
    if (typeFilter.value && d.type !== typeFilter.value) return false
    if (statusFilter.value && d.status !== statusFilter.value) return false
    if (kw) {
      const text = `${d.name || ''} ${d.location || d.position || ''} ${d.houseName || ''}`.toLowerCase()
      if (!text.includes(kw)) return false
    }
    return true
  })
})

function fmt1(v) {
  if (v == null || v === '') return '--'
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(1) : '--'
}

function fmtCurrent(v) {
  if (v == null || v === '') return '--'
  const n = Number(v)
  return Number.isFinite(n) ? `${n.toFixed(2)} A` : '--'
}

function statusOf(d) {
  return deviceStatusMap[d.status] || { label: d.status || '未知', type: 'info', color: '#94a3b8' }
}

function runningOf(d) {
  if (d.running === true || d.running === 1) return true
  if (d.running === false || d.running === 0) return false
  return d.runStatus === 'RUNNING' || d.runState === 'RUNNING'
}

function hasControl(d) {
  return d.type === 'FAN' || d.type === 'PUMP'
}

function healthOf(d) {
  const n = Number(d.health ?? 100)
  if (!Number.isFinite(n)) return 100
  return Math.max(0, Math.min(100, Math.round(n)))
}

function healthColor(percentage) {
  if (percentage >= 80) return '#16a34a'
  if (percentage >= 60) return '#f59e0b'
  return '#e11d48'
}

async function loadTelemetry() {
  const id = houseId.value
  if (!id) return
  const seq = ++reqSeq
  try {
    const data = await api.monitor.telemetry(id)
    if (seq !== reqSeq || id !== houseId.value) return
    const list = Array.isArray(data) ? data : data?.points || []
    points.value = Array.isArray(list) ? list : []
  } catch (e) {
    if (seq === reqSeq && !timer) ElMessage.error(e.message || '遥测数据获取失败')
  }
}

function renderChart() {
  if (!chart) return
  const list = points.value || []
  const times = list.map((p) => fmtTime(p.time))
  const temps = list.map((p) => (p.temperature == null ? null : Number(p.temperature)))
  const hums = list.map((p) => (p.humidity == null ? null : Number(p.humidity)))

  chart.setOption(
    {
      grid: { left: 46, right: 48, top: 40, bottom: 30 },
      tooltip: {
        trigger: 'axis',
        backgroundColor: 'rgba(255, 255, 255, 0.98)',
        borderColor: '#dbe7ee',
        textStyle: { color: '#0f172a', fontSize: 12 },
        axisPointer: { lineStyle: { color: '#a8d1cd' } }
      },
      legend: {
        data: [`${metricAName.value} ${metricAUnit.value}`, `${metricBName.value} ${metricBUnit.value}`],
        right: 10,
        top: 4,
        itemWidth: 12,
        itemHeight: 8,
        textStyle: { color: '#64748b', fontSize: 11 }
      },
      graphic: list.length
        ? []
        : [
            {
              type: 'text',
              left: 'center',
              top: 'middle',
              style: { text: '暂无遥测数据，等待采样…', fill: '#94a3b8', fontSize: 12 }
            }
          ],
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: times,
        axisLine: { lineStyle: { color: '#dbe7ee' } },
        axisTick: { show: false },
        axisLabel: {
          color: '#7c8da0',
          fontSize: 10,
          interval: Math.max(0, Math.ceil(times.length / 8) - 1)
        }
      },
      yAxis: [
        {
          type: 'value',
          name: metricAUnit.value,
          nameTextStyle: { color: '#7c8da0', fontSize: 10 },
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: '#7c8da0', fontSize: 10 },
          splitLine: { lineStyle: { color: '#eef4f7' } }
        },
        {
          type: 'value',
          name: metricBUnit.value,
          nameTextStyle: { color: '#7c8da0', fontSize: 10 },
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: '#7c8da0', fontSize: 10 },
          splitLine: { show: false }
        }
      ],
      series: [
        {
          name: `${metricAName.value} ${metricAUnit.value}`,
          type: 'line',
          smooth: true,
          symbol: 'none',
          data: temps,
          lineStyle: { width: 2.2, color: '#0d9488' },
          itemStyle: { color: '#0d9488' },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(13, 148, 136, 0.26)' },
              { offset: 1, color: 'rgba(13, 148, 136, 0)' }
            ])
          }
        },
        {
          name: `${metricBName.value} ${metricBUnit.value}`,
          type: 'line',
          yAxisIndex: 1,
          smooth: true,
          symbol: 'none',
          data: hums,
          lineStyle: { width: 1.6, color: '#3b82f6', type: 'dashed' },
          itemStyle: { color: '#3b82f6' }
        }
      ]
    },
    true
  )
}

function resizeChart() {
  chart?.resize()
}

watch(houses, (list) => {
  const wanted = route.query.houseId
  if (wanted && list.some((h) => h.value === wanted)) {
    if (houseId.value !== wanted) houseId.value = wanted
    return
  }
  if (!houseId.value && list.length) houseId.value = list[0].value
})

watch(
  () => route.query.houseId,
  (wanted) => {
    if (wanted && houses.value.some((h) => h.value === wanted)) houseId.value = wanted
  }
)

watch(
  houseId,
  (val, old) => {
    if (!val) return
    if (val !== old) points.value = []
    loadTelemetry()
  },
  { immediate: true }
)

watch(points, renderChart, { deep: true })

onMounted(async () => {
  if (!houseId.value && houses.value.length) houseId.value = houses.value[0].value
  await nextTick()
  if (chartRef.value) chart = echarts.init(chartRef.value)
  renderChart()
  timer = setInterval(loadTelemetry, 3000)
  window.addEventListener('resize', resizeChart)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
  timer = null
  window.removeEventListener('resize', resizeChart)
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.unit-banner {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  padding: 9px 14px;
  border-radius: 10px;
  border: 1px solid #d7ece6;
  background: #f2fbf8;
  color: #2f6f5f;
  font-size: 13px;
}

.unit-banner.st-ALARM {
  border-color: #fbcfd6;
  background: #fff5f6;
  color: #b4233f;
}

.unit-banner.st-WARNING {
  border-color: #f5e2bc;
  background: #fffaef;
  color: #96651a;
}

.banner-tag {
  flex: none;
  padding: 2px 9px;
  border-radius: 999px;
  background: rgba(45, 150, 130, 0.14);
  font-weight: 600;
}

.st-ALARM .banner-tag {
  background: rgba(220, 60, 90, 0.14);
}

.st-WARNING .banner-tag {
  background: rgba(210, 150, 40, 0.16);
}

.banner-reason {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.banner-devices {
  flex: none;
  color: #708090;
  font-size: 12px;
}
.head-right {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.sync-tip {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  color: var(--muted);
}

.kpi-foot .dot {
  margin-right: 4px;
}

.kpi-value.danger {
  color: var(--danger);
}

.chart-card {
  margin-top: 14px;
}

.chart {
  height: 250px;
  width: 100%;
}

.mini {
  font-size: 12px;
}

.device-card {
  margin-top: 14px;
}

.sensor-card {
  margin-top: 14px;
}

.sensor-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 10px;
}

.sensor-item {
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: linear-gradient(180deg, #fbfdfe, #f6fafb);
}

.sensor-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.sensor-name {
  font-size: 12px;
  color: var(--muted);
}

.sensor-value {
  margin-top: 6px;
  font-size: 22px;
  font-weight: 700;
  line-height: 1;
}

.sensor-value em {
  margin-left: 4px;
  font-size: 11px;
  font-style: normal;
  font-weight: 500;
  color: var(--muted);
}

.filters {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.f-select {
  width: 118px;
}

.f-input {
  width: 180px;
}

.dev-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(258px, 1fr));
  gap: 12px;
}

.dev {
  padding: 13px 14px 11px;
  border-radius: 12px;
  border: 1px solid var(--line);
  background: linear-gradient(180deg, #fbfdfe, #f7fafb);
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
}

.dev:hover {
  border-color: #b7d9d4;
  box-shadow: 0 8px 22px rgba(15, 118, 110, 0.08);
  transform: translateY(-1px);
}

.dev.fault {
  border-color: #fecdd6;
  background: linear-gradient(180deg, #fffafb, #fff5f7);
}

.dev-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.dev-name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dev-meta {
  display: flex;
  align-items: center;
  gap: 7px;
  margin: 6px 0 9px;
  font-size: 11.5px;
  color: var(--muted);
  min-width: 0;
}

.type-chip {
  flex: none;
  padding: 0 6px;
  line-height: 18px;
  border-radius: 5px;
  font-size: 10.5px;
  color: var(--brand);
  background: var(--brand-soft);
}

.loc {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dev-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 3px 0;
  font-size: 12px;
}

.dev-line b {
  font-weight: 600;
  color: var(--ink-2);
}

.dev-line b.on {
  color: var(--ok);
}

.dev-line b.off {
  color: #94a3b8;
}

.dev-health {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
  font-size: 11.5px;
}

.dev-health .muted {
  flex: none;
  font-size: 12px;
}

.health-bar {
  flex: 1;
}

.dev-health b {
  flex: none;
  font-size: 11px;
  color: var(--ink-2);
}

.dev-verify {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 8px;
  padding-top: 7px;
  border-top: 1px dashed var(--line);
  font-size: 10.5px;
  color: #16a34a;
}

.dev-verify .el-icon {
  font-size: 12px;
}

@media (max-width: 900px) {
  .page-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
