<template>
  <div>
    <el-row :gutter="12">
      <el-col v-for="card in cards" :key="card.label" :xs="12" :sm="8" :md="4">
        <div class="stat-card">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value" :style="{ color: card.color }">
            {{ card.value }}<span class="stat-unit">{{ card.unit }}</span>
          </div>
          <div class="text-muted">{{ card.tip }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="12" style="margin-top: 12px">
      <el-col :xs="24" :md="16">
        <div class="page-card">
          <h3 class="page-title">近 7 天产量趋势</h3>
          <div ref="trendRef" class="chart-box" />
        </div>
      </el-col>
      <el-col :xs="24" :md="8">
        <div class="page-card">
          <h3 class="page-title">设备状态分布</h3>
          <div ref="statusRef" class="chart-box" />
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="12" style="margin-top: 12px">
      <el-col :xs="24" :md="14">
        <div class="page-card">
          <h3 class="page-title">在制工单进度</h3>
          <el-table :data="orderProgress" size="small" border>
            <el-table-column prop="orderNo" label="工单号" width="150" />
            <el-table-column prop="materialName" label="产品" min-width="110" />
            <el-table-column prop="doneQty" label="完成/计划" width="110">
              <template #default="{ row }">{{ row.doneQty }} / {{ row.planQty }}</template>
            </el-table-column>
            <el-table-column label="进度" min-width="130">
              <template #default="{ row }">
                <el-progress :percentage="Math.min(Number(row.progress) || 0, 100)" :stroke-width="10" />
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
      <el-col :xs="24" :md="10">
        <div class="page-card">
          <h3 class="page-title">工序完成量（近 30 天）</h3>
          <div ref="processRef" class="chart-box" />
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="12" style="margin-top: 12px">
      <el-col :xs="24" :md="14">
        <div class="page-card">
          <h3 class="page-title">最新设备报警</h3>
          <el-table :data="alarms" size="small" border>
            <el-table-column prop="alarmCode" label="代码" width="130" />
            <el-table-column prop="message" label="内容" min-width="200" show-overflow-tooltip />
            <el-table-column prop="alarmLevel" label="等级" width="80">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.alarmLevel)">{{ statusText(row.alarmLevel) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="alarmTime" label="时间" width="160" />
          </el-table>
        </div>
      </el-col>
      <el-col :xs="24" :md="10">
        <div class="page-card">
          <h3 class="page-title">物料库存预警</h3>
          <el-table :data="stockAlerts" size="small" border>
            <el-table-column prop="materialName" label="物料" min-width="100" />
            <el-table-column prop="stock" label="当前库存" width="90" />
            <el-table-column prop="safetyStock" label="安全库存" width="90" />
            <el-table-column prop="gap" label="缺口" width="80">
              <template #default="{ row }"><span style="color: #f5222d">{{ row.gap }}</span></template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { deviceApi, dashboardApi, stockApi } from '../api'
import { PALETTE, useChart } from '../utils/useChart'
import { statusText, statusType } from '../utils/format'

const overview = ref({})
const orderProgress = ref([])
const processLoad = ref([])
const alarms = ref([])
const stockAlerts = ref([])
const trendRef = ref(null)
const statusRef = ref(null)
const processRef = ref(null)

const trendChart = useChart(trendRef)
const statusChart = useChart(statusRef)
const processChart = useChart(processRef)
let timer = null

const cards = computed(() => {
  const o = overview.value || {}
  return [
    { label: '今日产量', value: o.todayTotal ?? 0, unit: ' 件', tip: `良品 ${o.todayGood ?? 0} / 不良 ${o.todayBad ?? 0}`, color: '#1f6feb' },
    { label: '今日良品率', value: o.todayPassRate ?? 0, unit: ' %', tip: '当日报工良品占比', color: '#00b96b' },
    { label: '在制工单', value: o.activeOrders ?? 0, unit: ' 个', tip: `草稿 ${o.draftOrders ?? 0} 个待下达`, color: '#faad14' },
    { label: '订单完成率', value: o.orderProgress ?? 0, unit: ' %', tip: `报工 ${o.doneQty ?? 0} / 计划 ${o.planQty ?? 0}`, color: '#722ed1' },
    { label: '设备运行率', value: o.deviceUtilization ?? 0, unit: ' %', tip: `运行 ${o.runningDevices ?? 0} / 共 ${o.deviceTotal ?? 0} 台`, color: '#13c2c2' },
    { label: '未处理报警', value: o.unhandledAlarms ?? 0, unit: ' 条', tip: `库存预警 ${o.stockAlertCount ?? 0} 项`, color: '#f5222d' }
  ]
})

async function loadOverview () {
  const res = await dashboardApi.overview()
  overview.value = res.data || {}
}

async function loadTrend () {
  const res = await dashboardApi.outputTrend(7)
  const rows = res.data || []
  trendChart.render({
    color: PALETTE,
    tooltip: { trigger: 'axis' },
    legend: { data: ['报工总量', '良品', '不良'], right: 10 },
    grid: { left: 40, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: rows.map((r) => r.date.slice(5)) },
    yAxis: { type: 'value' },
    series: [
      { name: '报工总量', type: 'bar', barWidth: 18, data: rows.map((r) => r.total) },
      { name: '良品', type: 'bar', barWidth: 18, data: rows.map((r) => r.good) },
      { name: '不良', type: 'bar', barWidth: 18, data: rows.map((r) => r.bad) }
    ]
  })
}

async function loadStatus () {
  const res = await dashboardApi.deviceStatus()
  const map = { RUNNING: '运行中', IDLE: '待机', FAULT: '故障', OFFLINE: '离线' }
  const data = (res.data || []).map((item) => ({ name: map[item.status] || item.status, value: item.count }))
  statusChart.render({
    color: ['#00b96b', '#909399', '#f5222d', '#bfbfbf'],
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [
      {
        type: 'pie',
        radius: ['42%', '68%'],
        label: { formatter: '{b}\n{c} 台' },
        data
      }
    ]
  })
}

async function loadProcess () {
  const res = await dashboardApi.processLoad()
  const rows = res.data || []
  processChart.render({
    color: ['#1f6feb'],
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 20, bottom: 60 },
    xAxis: { type: 'category', data: rows.map((r) => r.processName), axisLabel: { interval: 0, rotate: 30 } },
    yAxis: { type: 'value' },
    series: [{ type: 'bar', barWidth: 22, data: rows.map((r) => r.qty) }]
  })
}

async function loadSide () {
  const [progress, alarmRes, alertRes] = await Promise.all([
    dashboardApi.orderProgress(),
    deviceApi.activeAlarms(),
    stockApi.alerts()
  ])
  orderProgress.value = progress.data || []
  alarms.value = alarmRes.data || []
  stockAlerts.value = alertRes.data || []
}

function resizeAll () {
  trendChart.resize()
  statusChart.resize()
  processChart.resize()
}

onMounted(async () => {
  await Promise.all([loadOverview(), loadTrend(), loadStatus(), loadProcess(), loadSide()])
  timer = setInterval(async () => {
    await Promise.all([loadOverview(), loadSide()])
  }, 15000)
  window.addEventListener('resize', resizeAll)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  window.removeEventListener('resize', resizeAll)
  trendChart.dispose()
  statusChart.dispose()
  processChart.dispose()
})
</script>

<style scoped>
.stat-unit {
  font-size: 13px;
  font-weight: 400;
  margin-left: 2px;
}
</style>
