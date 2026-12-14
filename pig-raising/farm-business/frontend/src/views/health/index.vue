<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">养殖健康分析</h2>
        <p class="page-desc">聚合饮水、采食、日龄、疫病记录，形成健康指标与趋势统计</p>
      </div>
      <div>
        <el-select v-model="days" style="width: 130px" @change="load">
          <el-option label="近 7 天" :value="7" />
          <el-option label="近 14 天" :value="14" />
          <el-option label="近 30 天" :value="30" />
        </el-select>
        <el-button type="primary" plain :icon="Refresh" style="margin-left: 10px" @click="load">刷新</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">当前存栏</div>
        <div class="stat-value">{{ data.livestockCount }}</div>
        <div class="stat-icon"><el-icon><Tickets /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="stat-label">健康评分</div>
        <div class="stat-value">{{ data.healthScore }}<span class="stat-unit">分</span></div>
        <div class="stat-icon"><el-icon><TrendCharts /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="stat-label">周期内累计饲喂</div>
        <div class="stat-value">{{ totalFeed }}<span class="stat-unit">kg</span></div>
        <div class="stat-icon"><el-icon><Dish /></el-icon></div>
      </div>
      <div class="stat-card warn">
        <div class="stat-label">待处理饮水告警</div>
        <div class="stat-value">{{ data.pendingAlerts }}<span class="stat-unit">条</span></div>
        <div class="stat-icon"><el-icon><Warning /></el-icon></div>
      </div>
      <div class="stat-card danger">
        <div class="stat-label">待处理疫病上报</div>
        <div class="stat-value">{{ data.pendingDiseases }}<span class="stat-unit">条</span></div>
        <div class="stat-icon"><el-icon><FirstAidKit /></el-icon></div>
      </div>
    </div>

    <div class="chart-grid" style="margin-top: 14px">
      <div class="chart-card">
        <div class="chart-title">采食与饮水趋势</div>
        <div ref="trendRef" class="chart"></div>
      </div>
      <div class="chart-card">
        <div class="chart-title">品种存栏结构</div>
        <div ref="breedRef" class="chart"></div>
      </div>
      <div class="chart-card">
        <div class="chart-title">异常告警与疫病趋势</div>
        <div ref="riskRef" class="chart"></div>
      </div>
      <div class="chart-card">
        <div class="chart-title">分区存栏占用</div>
        <div ref="zoneRef" class="chart"></div>
      </div>
    </div>

    <div class="card" style="margin-top: 14px">
      <div style="font-weight: 600; margin-bottom: 8px">健康评分说明</div>
      <div class="muted" style="font-size: 13px; line-height: 1.9">
        健康评分以 100 分为基准，根据待处理饮水告警（每条 -6 分）、待处理疫病上报（每条 -8 分）、当日饮水异常记录（每条 -2 分）动态计算，最低 50 分。
        建议优先处理待处理告警与疫病上报，并持续关注采食、饮水趋势变化。
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import { healthOverview } from '../../api'

const route = useRoute()
const days = ref(Number(route.query.days) > 0 ? Number(route.query.days) : 7)
const data = ref({
  livestockCount: 0,
  healthScore: 0,
  pendingAlerts: 0,
  pendingDiseases: 0,
  trend: [],
  breedDistribution: [],
  zoneStock: []
})

const trendRef = ref()
const breedRef = ref()
const riskRef = ref()
const zoneRef = ref()
let trendChart = null
let breedChart = null
let riskChart = null
let zoneChart = null

const totalFeed = computed(() => {
  const sum = (data.value.trend || []).reduce((acc, item) => acc + Number(item.feedAmount || 0), 0)
  return sum.toFixed(1)
})

const palette = ['#2f9e5f', '#f0a85c', '#5c9bd9', '#d97b7b', '#8c7bd9', '#57b8b0']

const load = async () => {
  data.value = await healthOverview(days.value)
  await nextTick()
  renderTrend()
  renderBreed()
  renderRisk()
  renderZone()
}

const renderTrend = () => {
  if (!trendChart) trendChart = echarts.init(trendRef.value)
  const trend = data.value.trend || []
  trendChart.setOption(
    {
      color: ['#2f9e5f', '#5c9bd9'],
      tooltip: { trigger: 'axis' },
      legend: { data: ['饲喂量(kg)', '平均流量(L/min)'], left: 'center', top: 0 },
      grid: { left: 46, right: 50, top: 40, bottom: 30 },
      xAxis: {
        type: 'category',
        data: trend.map((i) => i.date),
        axisLabel: { color: '#7c8c82' },
        axisLine: { lineStyle: { color: '#d5ded8' } }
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
    },
    true
  )
}

const renderBreed = () => {
  if (!breedChart) breedChart = echarts.init(breedRef.value)
  breedChart.setOption(
    {
      color: palette,
      tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
      legend: { bottom: 0, icon: 'circle', textStyle: { color: '#6b7a70' } },
      series: [
        {
          type: 'pie',
          radius: ['42%', '66%'],
          center: ['50%', '44%'],
          itemStyle: { borderColor: '#fff', borderWidth: 2 },
          label: { formatter: '{b}\n{c}' },
          data: data.value.breedDistribution || []
        }
      ]
    },
    true
  )
}

const renderRisk = () => {
  if (!riskChart) riskChart = echarts.init(riskRef.value)
  const trend = data.value.trend || []
  riskChart.setOption(
    {
      color: ['#e08a3c', '#d95c5c'],
      tooltip: { trigger: 'axis' },
      legend: { data: ['饮水告警', '疫病上报'], right: 10, top: 0 },
      grid: { left: 40, right: 20, top: 40, bottom: 30 },
      xAxis: {
        type: 'category',
        data: trend.map((i) => i.date),
        axisLabel: { color: '#7c8c82' },
        axisLine: { lineStyle: { color: '#d5ded8' } }
      },
      yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2ef' } } },
      series: [
        {
          name: '饮水告警',
          type: 'bar',
          barWidth: 14,
          itemStyle: { borderRadius: [4, 4, 0, 0] },
          data: trend.map((i) => i.alertCount)
        },
        {
          name: '疫病上报',
          type: 'line',
          smooth: true,
          symbolSize: 6,
          data: trend.map((i) => i.diseaseCount)
        }
      ]
    },
    true
  )
}

const renderZone = () => {
  if (!zoneChart) zoneChart = echarts.init(zoneRef.value)
  const list = data.value.zoneStock || []
  zoneChart.setOption(
    {
      color: ['#5cb883', '#cfe3d7'],
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { data: ['当前存栏', '设计容量'], right: 10, top: 0 },
      grid: { left: 44, right: 18, top: 40, bottom: 64 },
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
        },
        axisLine: { lineStyle: { color: '#d5ded8' } }
      },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef2ef' } } },
      series: [
        {
          name: '当前存栏',
          type: 'bar',
          barMaxWidth: 20,
          itemStyle: { borderRadius: [4, 4, 0, 0] },
          data: list.map((i) => i.value)
        },
        {
          name: '设计容量',
          type: 'bar',
          barMaxWidth: 20,
          itemStyle: { borderRadius: [4, 4, 0, 0] },
          data: list.map((i) => i.capacity)
        }
      ]
    },
    true
  )
}

const resize = () => {
  trendChart?.resize()
  breedChart?.resize()
  riskChart?.resize()
  zoneChart?.resize()
}

onMounted(() => {
  load()
  window.addEventListener('resize', resize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  trendChart?.dispose()
  breedChart?.dispose()
  riskChart?.dispose()
  zoneChart?.dispose()
})
</script>
