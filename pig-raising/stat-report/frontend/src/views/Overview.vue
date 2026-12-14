<template>
  <div class="page">
    <!-- 关键指标 -->
    <div class="grid grid--kpi">
      <KpiCard label="监测单元" :value="`${kpi.unitCount}`" unit="个" icon="OfficeBuilding" tone="green" sub="3 大类 · 18 个品种" />
      <KpiCard label="传感器在线" :value="`${kpi.onlineDevice}/${kpi.deviceCount}`" unit="台" icon="Cpu" tone="blue" sub="3 台离线待巡检" />
      <KpiCard label="今日采集数据" :value="kpi.todayRecords" unit="条" icon="DataLine" tone="violet" sub="较昨日 +5.8%" :trend="5.8" />
      <KpiCard label="今日告警" :value="kpi.todayAlarms" unit="次" icon="Bell" tone="amber" :sub="`待处理 ${kpi.pendingAlarms} 条`" />
      <KpiCard label="环境平均达标率" :value="kpi.passRate" unit="%" icon="CircleCheck" tone="red" sub="近 7 日全指标加权" />
    </div>

    <!-- 三大类 -->
    <div class="cat-cards">
      <div
        v-for="c in cats"
        :key="c.key"
        class="cat-card"
        :class="{ 'is-active': currentCategory === c.key }"
        :style="{ '--c': c.color }"
        @click="toggleCategory(c.key)"
      >
        <div class="cat-card__head">
          <span class="cat-badge">{{ c.short }}</span>
          <strong>{{ c.name }}</strong>
          <span class="cat-sub">{{ c.species.length }} 个品种</span>
          <span v-if="currentCategory === c.key" class="cat-on">筛选中</span>
        </div>
        <div class="cat-card__stats">
          <div class="cstat"><span>监测单元</span><b class="num">{{ c.unitCount }}</b></div>
          <div class="cstat"><span>采集指标</span><b class="num">{{ c.metricCount }}</b></div>
          <div class="cstat"><span>近 7 日达标率</span><b class="num" :class="c.passRate >= 96 ? 'ok' : 'warn'">{{ c.passRate }}%</b></div>
          <div class="cstat"><span>近 7 日告警</span><b class="num">{{ c.weekAlarms }}</b></div>
        </div>
        <div class="cat-card__species">{{ c.species.join(' · ') }}</div>
        <div class="cat-card__sensor"><el-icon><Cpu /></el-icon>{{ c.sensorText }}</div>
      </div>
    </div>

    <!-- 达标率趋势 + 告警等级 -->
    <div class="grid grid--left-right">
      <PanelCard title="近 24 小时各分类环境达标率" desc="按小时统计各分类全部指标的加权达标率">
        <BaseChart :option="rateTrendOption" height="300px" />
      </PanelCard>

      <PanelCard title="告警等级分布" desc="按一级 / 二级 / 三级规则分级统计">
        <template #extra>
          <span class="pill">{{ alarmTotal }} 条告警</span>
        </template>
        <BaseChart :option="levelOption" height="200px" />
        <div class="level-list">
          <div v-for="l in stats.byLevel" :key="l.key" class="level-row">
            <span class="dot" :style="{ background: l.color }" />
            <span class="name">{{ l.name }}</span>
            <span class="num">{{ l.count }}</span>
            <span class="pct">{{ pct(l.count) }}%</span>
          </div>
        </div>
      </PanelCard>
    </div>

    <!-- 指标达标率 / 能耗 / 入口 -->
    <div class="grid grid--3">
      <PanelCard title="达标率偏低的指标" desc="近 7 日全部监测单元，取最低的 6 项">
        <BaseChart :option="metricRateOption" height="246px" />
      </PanelCard>

      <PanelCard title="近 7 日综合能耗" desc="用电量（kWh）与折算费用">
        <template #extra>
          <span class="pill pill--blue">日均 {{ dailyEnergy }} kWh</span>
        </template>
        <BaseChart :option="energyOption" height="246px" />
      </PanelCard>

      <PanelCard title="子系统功能入口" desc="数据统计与报表分析 · 五大模块">
        <div class="entries">
          <router-link v-for="e in entries" :key="e.path" :to="e.path" class="entry">
            <span class="entry__icon"><el-icon><component :is="e.icon" /></el-icon></span>
            <span class="entry__main">
              <strong>{{ e.name }}</strong>
              <small>{{ e.desc }}</small>
            </span>
            <el-icon class="entry__arrow"><ArrowRight /></el-icon>
          </router-link>
        </div>
      </PanelCard>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import KpiCard from '../components/KpiCard.vue'
import PanelCard from '../components/PanelCard.vue'
import BaseChart from '../components/BaseChart.vue'
import {
  ALL_RECORDS,
  CATEGORIES,
  FARM,
  METRICS,
  METRIC_MAP,
  UNIT_MAP,
  categorySummary,
  energyByDay,
  overviewKpi,
  passRate,
  series,
  alarmStats
} from '../mock/data'
import { currentCategory } from '../store/ui'
import { areaGradient, baseTooltip, catAxis, grid, itemTooltip, legendStyle, valAxis } from '../utils/theme'
import { fetchOverview } from '../api/stat'

// 页面默认用本地演示数据渲染；后端（8105）可用时用真实统计结果覆盖顶部 KPI，
// 取数统一走 src/api 层，页面里不出现后端绝对地址。
const liveOverview = ref(null)
onMounted(async () => {
  liveOverview.value = await fetchOverview()
})

const kpi = computed(() => {
  const base = overviewKpi()
  const live = liveOverview.value
  if (!live) return base
  return {
    ...base,
    unitCount: live.unitCount ?? base.unitCount,
    deviceCount: live.sensorCount ?? base.deviceCount,
    onlineDevice: live.sensorOnline ?? base.onlineDevice,
    todayRecords: live.todayRecords ?? base.todayRecords,
    todayAlarms: live.weekAlarms ?? base.todayAlarms,
    passRate: live.passRate ?? base.passRate
  }
})

const stats = alarmStats()
const cats = categorySummary()
const alarmTotal = stats.total
const pct = (c) => (alarmTotal ? ((c / alarmTotal) * 100).toFixed(1) : '0.0')

const toggleCategory = (key) => {
  currentCategory.value = currentCategory.value === key ? '' : key
}

/* ---------------- 近 24 小时各分类达标率 ---------------- */
const rateTrendOption = computed(() => {
  const end = Math.floor(Date.now() / 3600000) * 3600000
  const start = end - 23 * 3600000
  const buckets = Array.from({ length: 24 }, () => {
    const o = {}
    CATEGORIES.forEach((c) => (o[c.key] = { ok: 0, n: 0 }))
    return o
  })
  ALL_RECORDS.forEach((r) => {
    if (r.t < start) return
    const idx = Math.floor((r.t - start) / 3600000)
    if (idx < 0 || idx > 23) return
    const b = buckets[idx][r.category]
    if (!b) return
    b.n += 1
    if (r.status === 'normal') b.ok += 1
  })
  const labels = buckets.map((_, i) => {
    const d = new Date(start + i * 3600000)
    return `${String(d.getHours()).padStart(2, '0')}:00`
  })
  return {
    tooltip: baseTooltip({ valueFormatter: (v) => `${v}%` }),
    legend: { ...legendStyle, top: 0 },
    grid: { ...grid, top: 38 },
    xAxis: catAxis(labels, { axisLabel: { color: '#8aa0ae', fontSize: 11, interval: 1 } }),
    yAxis: valAxis({ min: 88, max: 100, axisLabel: { formatter: '{value}%' } }),
    series: CATEGORIES.map((c) => ({
      name: c.name,
      type: 'line',
      smooth: true,
      symbol: 'none',
      data: buckets.map((b) => (b[c.key].n ? Number(((b[c.key].ok / b[c.key].n) * 100).toFixed(2)) : null)),
      lineStyle: { width: 2.2, color: c.color },
      itemStyle: { color: c.color },
      areaStyle: { color: areaGradient(c.color, 0.12) }
    }))
  }
})

/* ---------------- 告警等级分布 ---------------- */
const levelOption = computed(() => ({
  tooltip: itemTooltip({ formatter: '{b}<br/>告警数量：{c} 条（{d}%）' }),
  legend: { ...legendStyle, bottom: -4, top: 'auto', left: 'center' },
  series: [
    {
      type: 'pie',
      radius: ['56%', '76%'],
      center: ['50%', '44%'],
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 4 },
      label: {
        show: true,
        position: 'center',
        formatter: [`{a|${alarmTotal}}`, '{b|告警总数}'].join('\n'),
        rich: {
          a: { fontSize: 22, fontWeight: 700, color: '#16323f', lineHeight: 28 },
          b: { fontSize: 11, color: '#93a7b4', lineHeight: 16 }
        }
      },
      labelLine: { show: false },
      data: stats.byLevel.map((l) => ({ name: l.name, value: l.count, itemStyle: { color: l.color } }))
    }
  ]
}))

/* ---------------- 指标达标率 ---------------- */
const metricRateOption = computed(() => {
  const rows = METRICS.map((m) => {
    const pts = Object.keys(series)
      .filter((id) => series[id][m.key])
      .flatMap((id) => series[id][m.key])
    return { name: m.name === '空气温度' ? '空气温度' : m.name, value: passRate(pts, m), color: m.color }
  })
    .sort((a, b) => a.value - b.value)
    .slice(0, 6)

  return {
    tooltip: baseTooltip({ formatter: (p) => `${p[0].name}：达标率 ${p[0].value}%` }),
    grid: { left: 6, right: 48, top: 8, bottom: 4, containLabel: true },
    xAxis: valAxis({ max: 100, splitLine: { show: false }, axisLabel: { show: false } }),
    yAxis: catAxis(rows.map((r) => r.name), { axisLabel: { color: '#5c7484', fontSize: 12 }, axisLine: { show: false } }),
    series: [
      {
        type: 'bar',
        barWidth: 13,
        data: rows.map((r) => ({ value: r.value, itemStyle: { color: r.color, borderRadius: 7 } })),
        label: { show: true, position: 'right', formatter: '{c}%', color: '#4a6675', fontSize: 11, fontWeight: 600 },
        showBackground: true,
        backgroundStyle: { color: '#f1f5f8', borderRadius: 7 }
      }
    ]
  }
})

/* ---------------- 能耗趋势 ---------------- */
const days = energyByDay(7)
const dailyEnergy = Math.round(days.reduce((s, d) => s + d.electric, 0) / days.length)

const energyOption = computed(() => ({
  tooltip: baseTooltip(),
  grid: { ...grid, top: 24, left: 4 },
  xAxis: catAxis(days.map((d) => d.date)),
  yAxis: [
    valAxis(),
    valAxis({ axisLabel: { color: '#b6c6d0', fontSize: 11, formatter: '{value}元' }, splitLine: { show: false } })
  ],
  series: [
    {
      name: '综合用电',
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      data: days.map((d) => d.electric),
      lineStyle: { width: 2.4, color: '#2f7fe0' },
      itemStyle: { color: '#2f7fe0', borderColor: '#fff', borderWidth: 2 },
      areaStyle: { color: areaGradient('#2f7fe0', 0.28) }
    },
    {
      name: '折算费用',
      type: 'bar',
      barWidth: 12,
      yAxisIndex: 1,
      data: days.map((d) => Math.round(d.cost)),
      itemStyle: { color: 'rgba(20,160,107,.18)', borderRadius: [4, 4, 0, 0] }
    }
  ]
}))

/* ---------------- 功能入口 ---------------- */
const entries = [
  { path: '/query', name: '数据查询导出', desc: '条件检索 · 分页 · 明细导出', icon: 'Search' },
  { path: '/report', name: '统计分析报表', desc: '日报周报 · 异步生成 · 预览', icon: 'Document' },
  { path: '/energy', name: '能耗统计', desc: '分项能耗 · 费用核算 · 环比', icon: 'Lightning' },
  { path: '/trend', name: '环境趋势分析', desc: '多指标趋势 · 超标区间', icon: 'TrendCharts' },
  { path: '/alarm', name: '告警统计分析', desc: '等级分布 · 闭环率 · 时效', icon: 'Bell' }
]
</script>

<style scoped>
.cat-cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

@media (max-width: 1280px) {
  .cat-cards {
    grid-template-columns: minmax(0, 1fr);
  }
}

.cat-card {
  background: #fff;
  border-radius: 14px;
  padding: 16px 18px;
  box-shadow: 0 1px 2px rgba(13, 43, 38, 0.04), 0 10px 26px rgba(13, 43, 38, 0.05);
  border: 1px solid transparent;
  cursor: pointer;
  transition: all 0.18s ease;
  position: relative;
  overflow: hidden;
}

.cat-card::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: var(--c);
  opacity: 0.85;
}

.cat-card:hover {
  border-color: var(--c);
  transform: translateY(-1px);
}

.cat-card.is-active {
  border-color: var(--c);
  box-shadow: 0 10px 26px rgba(13, 43, 38, 0.12);
}

.cat-card__head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cat-badge {
  height: 20px;
  padding: 0 8px;
  border-radius: 6px;
  display: inline-flex;
  align-items: center;
  font-size: 11px;
  font-weight: 600;
  color: var(--c);
  background: color-mix(in srgb, var(--c) 12%, #fff);
}

.cat-card__head strong {
  font-size: 14px;
  color: var(--ink);
}

.cat-sub {
  font-size: 11.5px;
  color: var(--text-3);
}

.cat-on {
  margin-left: auto;
  font-size: 11px;
  color: var(--c);
  border: 1px solid currentColor;
  border-radius: 999px;
  padding: 0 7px;
  line-height: 16px;
}

.cat-card__stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin: 12px 0 10px;
}

.cstat {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.cstat span {
  font-size: 11.5px;
  color: var(--text-3);
}

.cstat b {
  font-size: 18px;
  color: var(--ink);
  line-height: 1.1;
}

.cstat b.ok {
  color: var(--brand);
}

.cstat b.warn {
  color: #d9822b;
}

.cat-card__species {
  font-size: 12px;
  color: #4a6675;
  padding: 8px 0;
  border-top: 1px dashed #eef2f6;
}

.cat-card__sensor {
  display: flex;
  align-items: flex-start;
  gap: 5px;
  font-size: 11.5px;
  color: var(--text-3);
  line-height: 1.6;
}

.level-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 6px;
  padding-top: 10px;
  border-top: 1px dashed #eef2f6;
}

.level-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: #5c7484;
}

.level-row .dot {
  width: 8px;
  height: 8px;
  border-radius: 3px;
}

.level-row .name {
  flex: 1;
}

.level-row .num {
  font-weight: 600;
  color: #25414f;
}

.level-row .pct {
  width: 46px;
  text-align: right;
  color: #93a7b4;
}

.entries {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.entry {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: 10px;
  background: #f7fafb;
  border: 1px solid #eef2f6;
  text-decoration: none;
  transition: all 0.18s ease;
}

.entry:hover {
  background: #f0f9f4;
  border-color: #cfe9db;
  transform: translateX(2px);
}

.entry__icon {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  background: #e8f6ef;
  color: #14a06b;
  font-size: 14px;
}

.entry__main {
  flex: 1;
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.entry__main strong {
  font-size: 13px;
  color: #25414f;
}

.entry__main small {
  font-size: 11px;
  color: #93a7b4;
}

.entry__arrow {
  color: #b6c6d0;
  font-size: 12px;
}
</style>
