<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">养殖总览</h2>
        <p class="page-desc">栏舍、存栏、饲喂、饮水与疫病数据汇总看板</p>
      </div>
      <div>
        <el-radio-group v-model="category" @change="load" style="margin-right: 12px">
          <el-radio-button v-for="c in categoryOptions" :key="c.code" :label="c.code">{{ c.name }}</el-radio-button>
        </el-radio-group>
        <el-radio-group v-model="days" @change="load" style="margin-right: 12px">
          <el-radio-button :value="7">近7天</el-radio-button>
          <el-radio-button :value="14">近14天</el-radio-button>
          <el-radio-button :value="30">近30天</el-radio-button>
        </el-radio-group>
        <el-button type="primary" plain :icon="Refresh" @click="load">刷新数据</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div
        v-for="item in stats"
        :key="item.label"
        class="stat-card"
        :class="item.cls"
        style="cursor: pointer"
        :title="item.to ? '点击查看明细' : ''"
        @click="goDrill(item)"
      >
        <div class="stat-label">{{ item.label }}</div>
        <div class="stat-value">
          {{ item.value }}<span class="stat-unit">{{ item.unit }}</span>
        </div>
        <div class="stat-icon">
          <el-icon><component :is="item.icon" /></el-icon>
        </div>
      </div>
    </div>

    <div class="chart-grid">
      <div class="chart-card">
        <div class="chart-title">近 {{ days }} 日饲喂量与饮水流量趋势</div>
        <div ref="trendRef" class="chart"></div>
      </div>
      <div class="chart-card">
        <div class="chart-title">{{ category ? '品种存栏分布' : '品类存栏分布（畜禽 / 水产 / 设施）' }}</div>
        <div ref="breedRef" class="chart"></div>
      </div>
      <div class="chart-card" style="grid-column: 1 / -1">
        <div class="chart-title">各分区当前存栏</div>
        <div ref="zoneRef" class="chart" style="height: 260px"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import { healthOverview } from '../api'

const router = useRouter()
const days = ref(7)

const data = ref({
  barnCount: 0,
  zoneCount: 0,
  livestockCount: 0,
  todayFeed: 0,
  todayWaterAvg: 0,
  pendingAlerts: 0,
  pendingDiseases: 0,
  healthScore: 0,
  trend: [],
  breedDistribution: [],
  zoneStock: []
})

const trendRef = ref()
const breedRef = ref()
const zoneRef = ref()
let trendChart = null
let breedChart = null
let zoneChart = null

const category = ref('')
const categoryOptions = [
  { code: '', name: '全部' },
  { code: 'LIVESTOCK', name: '畜禽养殖' },
  { code: 'AQUATIC', name: '水产养殖' },
  { code: 'GREENHOUSE', name: '设施种植' }
]
const stats = computed(() => {
  const cat = category.value || undefined
  const d = days.value
  return [
    { label: '栏舍总数', value: data.value.barnCount, unit: '个', icon: 'OfficeBuilding', to: { path: '/barn' } },
    { label: '分区总数', value: data.value.zoneCount, unit: '个', icon: 'Grid', to: { path: '/zone' } },
    { label: '当前存栏', value: data.value.livestockCount, unit: '', icon: 'Tickets', to: { path: '/livestock', query: { category: cat, days: d } } },
    { label: '健康评分', value: data.value.healthScore, unit: '分', icon: 'TrendCharts', to: { path: '/health', query: { days: d } } },
    { label: `近${d}日饲喂量`, value: data.value.todayFeed, unit: 'kg', icon: 'Dish', to: { path: '/feeding' } },
    { label: `近${d}日平均流量`, value: data.value.todayWaterAvg, unit: 'L/min', icon: 'Odometer', to: { path: '/water' } },
    { label: '待处理告警', value: data.value.pendingAlerts, unit: '条', icon: 'Warning', cls: 'warn', to: { path: '/water', query: { tab: 'alert' } } },
    { label: '待处理疫病', value: data.value.pendingDiseases, unit: '条', icon: 'FirstAidKit', cls: 'danger', to: { path: '/disease', query: { status: 'PENDING' } } }
  ]
})

const palette = ['#2f9e5f', '#f0a85c', '#5c9bd9', '#d97b7b', '#8c7bd9', '#57b8b0']

const load = async () => {
  data.value = await healthOverview(days.value, category.value || undefined)
  await nextTick()
  renderTrend()
  renderBreed()
  renderZone()
}

const renderTrend = () => {
  if (!trendChart) trendChart = echarts.init(trendRef.value)
  const trend = data.value.trend || []
  trendChart.setOption({
    color: ['#2f9e5f', '#5c9bd9'],
    tooltip: { trigger: 'axis' },
    legend: { data: ['饲喂量(kg)', '平均流量(L/min)'], left: 'center', top: 0 },
    grid: { left: 44, right: 48, top: 40, bottom: 30 },
    xAxis: {
      type: 'category',
      data: trend.map((i) => i.date),
      axisLine: { lineStyle: { color: '#d5ded8' } },
      axisLabel: { color: '#7c8c82' }
    },
    yAxis: [
      { type: 'value', name: 'kg', splitLine: { lineStyle: { color: '#eef2ef' } } },
      { type: 'value', name: 'L/min', splitLine: { show: false } }
    ],
    series: [
      {
        name: '饲喂量(kg)',
        type: 'bar',
        barWidth: 16,
        itemStyle: { borderRadius: [4, 4, 0, 0] },
        data: trend.map((i) => i.feedAmount)
      },
      {
        name: '平均流量(L/min)',
        type: 'line',
        smooth: true,
        yAxisIndex: 1,
        symbolSize: 6,
        data: trend.map((i) => i.waterFlow)
      }
    ]
  })
}

const renderBreed = () => {
  if (!breedChart) breedChart = echarts.init(breedRef.value)
  breedChart.setOption({
    color: palette,
    tooltip: { trigger: 'item', formatter: `{b}: {c} ({d}%)` },
    legend: { bottom: 0, icon: 'circle', textStyle: { color: '#6b7a70' } },
    series: [
      {
        type: 'pie',
        radius: ['45%', '68%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { formatter: `{b}\n{c}` },
        data: data.value.breedDistribution || []
      }
    ]
  })
}

const renderZone = () => {
  if (!zoneChart) zoneChart = echarts.init(zoneRef.value)
  const list = data.value.zoneStock || []
  zoneChart.setOption({
    color: ['#2f9e5f'],
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 50, right: 20, top: 24, bottom: 64 },
    xAxis: {
      type: 'category',
      data: list.map((i) => i.name),
      axisLabel: {
        color: '#4a5d50',
        fontSize: 12,
        interval: 0,
        formatter: (val) => {
          const p = val.split('-')
          return p.length > 1 ? p[0] + '\n' + p.slice(1).join('-') : val
        }
      }
    },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef2ef' } } },
    series: [
      {
        type: 'bar',
        barMaxWidth: 34,
        itemStyle: { borderRadius: [4, 4, 0, 0] },
        label: { show: true, position: 'top', color: '#4a5d50' },
        data: list.map((i) => i.value)
      }
    ]
  })
}

const resize = () => {
  trendChart?.resize()
  breedChart?.resize()
  zoneChart?.resize()
}

const goDrill = (item) => {
  if (!item.to) return
  router.push(item.to)
}

onMounted(() => {
  load()
  window.addEventListener('resize', resize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  trendChart?.dispose()
  breedChart?.dispose()
  zoneChart?.dispose()
})
</script>

<style scoped>
.stat-card {
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(47, 158, 95, 0.15);
}
</style>
