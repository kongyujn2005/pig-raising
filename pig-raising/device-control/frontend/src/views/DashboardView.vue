<template>
  <div class="dashboard">
    <header class="dash-head">
      <div class="title-wrap">
        <h1>综合态势大屏</h1>
        <p>设备态势与业务闭环实时可视化 · 异常优先展示</p>
      </div>
      <div class="meta">
        <span class="demo-tag">演示数据 · 模拟采集</span>
        <span class="meta-item">引擎 TICK <b class="mono">{{ engineTick }}</b></span>
        <span class="meta-item">同步 <b class="mono">{{ store.lastSync || '--:--:--' }}</b></span>
        <span class="live" :class="statusTone"><i class="live-dot" />{{ statusText }}</span>
        <span class="clock mono">{{ now }}</span>
      </div>
    </header>

    <section class="kpis">
      <article v-for="k in kpis" :key="k.label" class="dkpi" :class="k.tone">
        <div class="kpi-label">{{ k.label }}</div>
        <div class="kpi-num mono">
          {{ k.value }}<small v-if="k.unit">{{ k.unit }}</small>
        </div>
        <div class="kpi-foot">{{ k.foot }}</div>
      </article>
    </section>

    <section class="cat-bar">
      <button
        class="cat-tab"
        :class="{ active: activeCategory === 'ALL' }"
        @click="activeCategory = 'ALL'"
      >
        <span>全部单元</span>
        <b>{{ houses.length }}</b>
        <em v-if="abnormalTotal" class="bad">{{ abnormalTotal }} 异常</em>
      </button>
      <button
        v-for="c in categoryTabs"
        :key="c.category"
        class="cat-tab"
        :class="{ active: activeCategory === c.category }"
        @click="activeCategory = c.category"
      >
        <span>{{ c.categoryName }}</span>
        <b>{{ c.total }}</b>
        <em v-if="c.abnormal" class="bad">{{ c.abnormal }} 异常</em>
        <em v-else class="good">正常</em>
      </button>
      <span class="cat-note">异常优先 · 正常单元自动折叠</span>
    </section>

    <section class="main-grid">
      <aside class="panel house-panel">
        <div class="panel-head">
          <span class="panel-title">异常与单元</span>
          <span class="panel-hint">{{ activeCategoryLabel }} · {{ abnormalHouses.length }} 异常</span>
        </div>
        <div class="house-list">
          <div
            v-for="h in abnormalHouses"
            :key="h.houseId"
            class="unit"
            :class="'st-' + (h.status || 'NORMAL')"
          >
            <div class="unit-top">
              <span class="unit-name">{{ h.houseName || h.houseId }}</span>
              <span class="status-pill" :class="'st-' + (h.status || 'NORMAL')">
                {{ h.statusName || statusLabel(h.status) }}
              </span>
            </div>
            <div class="unit-meta">
              <span class="sp-cat">{{ h.categoryName || '--' }}</span>
              <span class="sp-name">{{ h.speciesName || '--' }}</span>
              <span v-if="h.locked" class="lock-tag">人工锁定</span>
            </div>
            <div class="unit-reason" :title="h.statusReason">
              {{ h.statusReason || '指标需要关注' }}
            </div>
            <div class="unit-metrics">
              <span class="metric">
                <em>{{ h.metricAName || '温度' }}</em>
                <b class="mono">{{ fmt1(h.temperature) }}</b>
                <small>{{ h.metricAUnit || '℃' }}</small>
              </span>
              <span class="metric">
                <em>{{ h.metricBName || '湿度' }}</em>
                <b class="mono">{{ fmt1(h.humidity) }}</b>
                <small>{{ h.metricBUnit || '%' }}</small>
              </span>
            </div>
            <div class="unit-foot">
              <span>设备 {{ h.onlineCount ?? 0 }}/{{ h.deviceCount ?? 0 }} 在线</span>
              <span class="unit-acts">
                <router-link :to="`/monitor?houseId=${h.houseId}`">详情</router-link>
                <router-link :to="`/control?houseId=${h.houseId}`">接管</router-link>
              </span>
            </div>
          </div>

          <div v-if="!abnormalHouses.length" class="all-clear">
            <b>全部正常</b>
            <span>当前筛选范围内没有异常单元</span>
          </div>

          <div class="normal-fold" @click="showNormal = !showNormal">
            <span>正常单元 {{ normalHouses.length }} 个</span>
            <span class="fold-act">{{ showNormal ? '收起' : '展开查看' }}</span>
          </div>
          <template v-if="showNormal">
            <div v-for="h in normalHouses" :key="h.houseId" class="unit compact">
              <div class="unit-top">
                <span class="unit-name">{{ h.houseName }}</span>
                <span class="status-pill st-NORMAL">正常</span>
              </div>
              <div class="unit-metrics">
                <span class="metric">
                  <em>{{ h.metricAName }}</em>
                  <b class="mono">{{ fmt1(h.temperature) }}</b>
                  <small>{{ h.metricAUnit || '℃' }}</small>
                </span>
                <span class="metric">
                  <em>{{ h.metricBName }}</em>
                  <b class="mono">{{ fmt1(h.humidity) }}</b>
                  <small>{{ h.metricBUnit || '%' }}</small>
                </span>
              </div>
            </div>
          </template>
        </div>
      </aside>

      <div class="mid-col">
        <section class="panel trend-panel">
          <div class="panel-head">
            <span class="panel-title">{{ trendAName }} / {{ trendBName }}趋势 · {{ trendHouseName }}</span>
            <span class="panel-hint">{{ trend.length }} 个采样点 · 3 秒刷新</span>
          </div>
          <div ref="trendRef" class="chart"></div>
        </section>

        <section class="panel log-panel">
          <div class="panel-head">
            <span class="panel-title">最近执行记录</span>
            <span class="panel-hint">AUTO / MANUAL</span>
          </div>
          <div class="log-list">
            <div v-for="(log, i) in recentLogs" :key="log.id || i" class="log">
              <span class="log-time mono">{{ fmtTime(log.time) }}</span>
              <span class="log-house">{{ log.houseName || log.houseId || '--' }}</span>
              <span class="log-text">{{ log.detail || log.reason || log.ruleName || '--' }}</span>
              <span class="log-result" :class="resultTone(log)">{{ resultLabel(log) }}</span>
            </div>
            <div v-if="!recentLogs.length" class="empty">暂无执行记录</div>
          </div>
        </section>
      </div>

      <aside class="right-col">
        <section class="panel donut-panel">
          <div class="panel-head">
            <span class="panel-title">设备类型分布</span>
            <span class="panel-hint">{{ totals.deviceCount || 0 }} 台</span>
          </div>
          <div ref="donutRef" class="donut"></div>
        </section>

        <section class="panel alarm-panel">
          <div class="panel-head">
            <span class="panel-title">活跃告警</span>
            <span class="panel-hint">{{ totals.activeAlarms || 0 }} 条未处理</span>
          </div>
          <div class="alarm-list">
            <div v-for="(a, i) in recentAlarms" :key="a.id || i" class="alarm">
              <div class="alarm-top">
                <el-tag size="small" :type="levelType(a.level)" effect="dark">
                  {{ a.levelName || levelLabel(a.level) }}
                </el-tag>
                <span class="alarm-time mono">{{ fmtTime(a.time) }}</span>
              </div>
              <div class="alarm-msg">{{ a.message || '--' }}</div>
              <div class="alarm-house">{{ a.houseName || a.houseId || '--' }}</div>
            </div>
            <div v-if="!recentAlarms.length" class="empty">告警已清零，运行平稳</div>
          </div>
        </section>
      </aside>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { store } from '../store'
import { fmtTime } from '../utils/format'

const now = ref('')
const activeCategory = ref('ALL')
const showNormal = ref(false)
const trendRef = ref(null)
const donutRef = ref(null)
let trendChart = null
let donutChart = null
let clockTimer = null

const totals = computed(() => store.overview?.totals || {})
const houses = computed(() => store.overview?.houses || store.snapshot?.houses || [])
const trend = computed(() => store.overview?.trend || [])
const typeStats = computed(() => store.overview?.deviceTypeStats || [])
const recentLogs = computed(() => (store.overview?.recentLogs || []).slice(0, 8))
const recentAlarms = computed(() => (store.overview?.recentAlarms || []).slice(0, 4))

const categoryTabs = computed(() => {
  const map = new Map()
  houses.value.forEach((h) => {
    const key = h.category || 'OTHER'
    if (!map.has(key)) {
      map.set(key, { category: key, categoryName: h.categoryName || '其他', total: 0, abnormal: 0 })
    }
    const item = map.get(key)
    item.total += 1
    if (h.status && h.status !== 'NORMAL') item.abnormal += 1
  })
  return Array.from(map.values())
})

const visibleHouses = computed(() =>
  activeCategory.value === 'ALL'
    ? houses.value
    : houses.value.filter((h) => h.category === activeCategory.value)
)

const abnormalHouses = computed(() =>
  visibleHouses.value
    .filter((h) => h.status && h.status !== 'NORMAL')
    .sort((a, b) => {
      const rank = { ALARM: 0, WARNING: 1 }
      return (rank[a.status] ?? 2) - (rank[b.status] ?? 2)
    })
)

const normalHouses = computed(() => visibleHouses.value.filter((h) => !h.status || h.status === 'NORMAL'))
const abnormalTotal = computed(() => houses.value.filter((h) => h.status && h.status !== 'NORMAL').length)
const activeCategoryLabel = computed(() => {
  if (activeCategory.value === 'ALL') return '全部'
  return categoryTabs.value.find((c) => c.category === activeCategory.value)?.categoryName || '全部'
})

const onlineRate = computed(() =>
  totals.value.deviceCount
    ? `${Math.round((totals.value.onlineCount / totals.value.deviceCount) * 100)}%`
    : '--'
)

const kpis = computed(() => [
  {
    label: '监控单元',
    value: houses.value.length,
    unit: '个',
    foot: `${categoryTabs.value.length} 大类 · ${totals.value.speciesCount || '--'} 个品种`,
    tone: ''
  },
  {
    label: '异常单元',
    value: abnormalTotal.value,
    unit: '个',
    foot: `告警 ${totals.value.alarmUnits || 0} · 关注 ${totals.value.warningUnits || 0}`,
    tone: abnormalTotal.value ? 'danger' : 'ok'
  },
  {
    label: '在线设备',
    value: totals.value.onlineCount || 0,
    unit: '台',
    foot: `在线率 ${onlineRate.value}`,
    tone: 'ok'
  },
  {
    label: '活跃告警',
    value: totals.value.activeAlarms || 0,
    unit: '条',
    foot: `${totals.value.faultCount || 0} 台设备故障`,
    tone: 'danger'
  },
  {
    label: '今日自动执行',
    value: totals.value.todayExecutions || 0,
    unit: '次',
    foot: `启用规则 ${totals.value.ruleCount || 0} 条`,
    tone: 'warn'
  }
])

const engineTick = computed(() => store.engine?.tick ?? store.engine?.tickCount ?? '--')

const statusTone = computed(() => {
  if (!store.backendOnline) return 'off'
  if (totals.value.alarmUnits) return 'alarm'
  if (totals.value.warningUnits) return 'warn'
  return 'ok'
})

const statusText = computed(() => {
  if (!store.backendOnline) return '数据链路中断'
  if (totals.value.alarmUnits) return `${totals.value.alarmUnits} 个单元告警`
  if (totals.value.warningUnits) return `${totals.value.warningUnits} 个单元需关注`
  return '全部单元正常'
})

const trendEnv = computed(() =>
  houses.value.find((h) => h.houseId === (store.overview?.trendHouse || 'HOUSE-1'))
)
const trendAName = computed(() => trendEnv.value?.metricAName || '温度')
const trendAUnit = computed(() => trendEnv.value?.metricAUnit || '℃')
const trendBName = computed(() => trendEnv.value?.metricBName || '湿度')
const trendBUnit = computed(() => trendEnv.value?.metricBUnit || '%')
const trendHouseName = computed(() => trendEnv.value?.houseName || store.overview?.trendHouse || '--')

function fmt1(v) {
  return v === null || v === undefined || Number.isNaN(Number(v)) ? '--' : Number(v).toFixed(1)
}

function statusLabel(status) {
  return status === 'ALARM' ? '告警' : status === 'WARNING' ? '关注' : '正常'
}

function levelLabel(level) {
  return level === 'CRITICAL' ? '严重' : level === 'MAJOR' ? '重要' : '次要'
}

function levelType(level) {
  return level === 'CRITICAL' ? 'danger' : level === 'MAJOR' ? 'warning' : 'info'
}

function resultLabel(log) {
  if (log.resultName) return log.resultName
  const map = {
    SUCCESS: '执行成功',
    FAILED: '执行失败',
    RETRYING: '重试中',
    SKIPPED: '已跳过',
    FAILOVER: '备用切换'
  }
  return map[log.result] || log.result || '--'
}

function resultTone(log) {
  if (log.result === 'FAILED') return 'bad'
  if (log.result === 'FAILOVER' || log.result === 'RETRYING') return 'warn'
  return 'ok'
}

function renderTrend() {
  if (!trendRef.value) return
  if (!trendChart) trendChart = echarts.init(trendRef.value)
  const list = trend.value || []
  const labels = list.map((p) => p.time || '')
  const a = list.map((p) => p.temperature)
  const b = list.map((p) => p.humidity)
  trendChart.setOption(
    {
      backgroundColor: 'transparent',
      tooltip: {
        trigger: 'axis',
        backgroundColor: 'rgba(8, 28, 40, 0.92)',
        borderColor: 'rgba(80, 200, 220, 0.35)',
        textStyle: { color: '#d9f1f8', fontSize: 12 }
      },
      legend: {
        data: [`${trendAName.value} ${trendAUnit.value}`, `${trendBName.value} ${trendBUnit.value}`],
        right: 6,
        top: 0,
        itemWidth: 12,
        itemHeight: 8,
        textStyle: { color: '#8fb3c4', fontSize: 11 }
      },
      grid: { left: 44, right: 46, top: 34, bottom: 28 },
      xAxis: {
        type: 'category',
        data: labels,
        boundaryGap: false,
        axisLine: { lineStyle: { color: 'rgba(120, 170, 190, 0.25)' } },
        axisTick: { show: false },
        axisLabel: { color: '#7898ab', fontSize: 10, interval: Math.max(0, Math.floor(labels.length / 8) - 1) }
      },
      yAxis: [
        {
          type: 'value',
          name: trendAUnit.value,
          nameTextStyle: { color: '#7898ab', fontSize: 10 },
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: '#7898ab', fontSize: 10 },
          splitLine: { lineStyle: { color: 'rgba(120, 170, 190, 0.1)' } }
        },
        {
          type: 'value',
          name: trendBUnit.value,
          nameTextStyle: { color: '#7898ab', fontSize: 10 },
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: '#7898ab', fontSize: 10 },
          splitLine: { show: false }
        }
      ],
      series: [
        {
          name: `${trendAName.value} ${trendAUnit.value}`,
          type: 'line',
          smooth: true,
          symbol: 'none',
          data: a,
          lineStyle: { width: 2, color: '#2dd4bf' },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(45, 212, 191, 0.32)' },
              { offset: 1, color: 'rgba(45, 212, 191, 0)' }
            ])
          }
        },
        {
          name: `${trendBName.value} ${trendBUnit.value}`,
          type: 'line',
          smooth: true,
          symbol: 'none',
          yAxisIndex: 1,
          data: b,
          lineStyle: { width: 2, color: '#f0b84a' },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(240, 184, 74, 0.22)' },
              { offset: 1, color: 'rgba(240, 184, 74, 0)' }
            ])
          }
        }
      ]
    },
    true
  )
}

function renderDonut() {
  if (!donutRef.value) return
  if (!donutChart) donutChart = echarts.init(donutRef.value)
  const data = typeStats.value.map((item) => ({ name: item.name, value: item.total }))
  donutChart.setOption(
    {
      backgroundColor: 'transparent',
      tooltip: {
        trigger: 'item',
        backgroundColor: 'rgba(8, 28, 40, 0.92)',
        borderColor: 'rgba(80, 200, 220, 0.35)',
        textStyle: { color: '#d9f1f8', fontSize: 12 }
      },
      color: ['#2dd4bf', '#38bdf8', '#f0b84a', '#a78bfa', '#fb7185', '#34d399'],
      legend: {
        bottom: 0,
        icon: 'circle',
        itemWidth: 8,
        itemHeight: 8,
        textStyle: { color: '#8fb3c4', fontSize: 11 }
      },
      series: [
        {
          type: 'pie',
          radius: ['48%', '70%'],
          center: ['50%', '44%'],
          avoidLabelOverlap: true,
          itemStyle: { borderColor: '#0b2233', borderWidth: 2 },
          label: { show: false },
          data
        }
      ]
    },
    true
  )
}

function tickClock() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  now.value = `${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

function resizeCharts() {
  trendChart?.resize()
  donutChart?.resize()
}

onMounted(async () => {
  tickClock()
  clockTimer = setInterval(tickClock, 1000)
  await nextTick()
  renderTrend()
  renderDonut()
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  if (clockTimer) clearInterval(clockTimer)
  window.removeEventListener('resize', resizeCharts)
  trendChart?.dispose()
  donutChart?.dispose()
  trendChart = null
  donutChart = null
})

watch([trend, typeStats], () => {
  renderTrend()
  renderDonut()
}, { deep: true })

watch([trendAName, trendBName, trendAUnit, trendBUnit], () => {
  renderTrend()
})
</script>

<style scoped>
.dashboard {
  min-height: 100%;
  padding: 16px 18px 20px;
  background:
    radial-gradient(1200px 500px at 15% -10%, rgba(20, 90, 110, 0.35), transparent 60%),
    radial-gradient(900px 420px at 100% 0%, rgba(20, 70, 120, 0.28), transparent 55%),
    #071522;
  color: #cfe6ef;
}

.dash-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
}

.title-wrap h1 {
  margin: 0;
  font-size: 22px;
  letter-spacing: 2px;
  color: #eafaff;
  font-weight: 700;
}

.title-wrap p {
  margin: 5px 0 0;
  font-size: 12px;
  color: #6d8ea0;
  letter-spacing: 0.5px;
}

.meta {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.demo-tag {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  color: #8fd6c0;
  border: 1px solid rgba(80, 200, 170, 0.35);
  background: rgba(80, 200, 170, 0.1);
}

.meta-item {
  font-size: 11px;
  color: #7898ab;
}

.meta-item b {
  color: #b9dcea;
  font-weight: 600;
  margin-left: 2px;
}

.live {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  padding: 3px 9px;
  border-radius: 999px;
  color: #7fd6b2;
  background: rgba(80, 200, 150, 0.1);
  border: 1px solid rgba(80, 200, 150, 0.25);
}

.live.warn {
  color: #f5cd7a;
  background: rgba(240, 180, 70, 0.1);
  border-color: rgba(240, 180, 70, 0.3);
}

.live.alarm {
  color: #ff9b9b;
  background: rgba(255, 90, 90, 0.12);
  border-color: rgba(255, 90, 90, 0.32);
}

.live.off {
  color: #94a3b8;
  background: rgba(148, 163, 184, 0.1);
  border-color: rgba(148, 163, 184, 0.25);
}

.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  box-shadow: 0 0 8px currentColor;
}

.clock {
  font-size: 13px;
  color: #9fc6da;
  letter-spacing: 1px;
}

.kpis {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 12px;
}

.dkpi {
  padding: 11px 14px;
  border-radius: 10px;
  border: 1px solid rgba(120, 170, 190, 0.16);
  background: linear-gradient(180deg, rgba(18, 44, 60, 0.8), rgba(10, 28, 40, 0.78));
}

.dkpi.danger {
  border-color: rgba(255, 90, 90, 0.28);
}

.dkpi.ok {
  border-color: rgba(80, 200, 150, 0.22);
}

.dkpi.warn {
  border-color: rgba(240, 180, 70, 0.24);
}

.kpi-label {
  font-size: 11px;
  color: #7c9cad;
  letter-spacing: 0.5px;
}

.kpi-num {
  margin-top: 4px;
  font-size: 26px;
  font-weight: 700;
  color: #e6f7fd;
  line-height: 1.15;
}

.kpi-num small {
  font-size: 11px;
  font-weight: 400;
  color: #7c9cad;
  margin-left: 3px;
}

.dkpi.danger .kpi-num {
  color: #ff9b9b;
}

.kpi-foot {
  margin-top: 4px;
  font-size: 10.5px;
  color: #6d8ea0;
}

.cat-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 12px;
  flex-wrap: wrap;
}

.cat-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 12px;
  border-radius: 8px;
  border: 1px solid rgba(120, 170, 190, 0.18);
  background: rgba(16, 38, 54, 0.6);
  color: #a8c4d2;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.16s ease;
}

.cat-tab:hover {
  border-color: rgba(80, 200, 200, 0.4);
  color: #d6eef6;
}

.cat-tab.active {
  border-color: rgba(80, 210, 200, 0.65);
  background: rgba(40, 120, 130, 0.35);
  color: #e8fbff;
  box-shadow: 0 0 0 1px rgba(80, 210, 200, 0.15) inset;
}

.cat-tab b {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 14px;
  color: #eaf7fb;
}

.cat-tab em {
  font-style: normal;
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 999px;
}

.cat-tab em.bad {
  color: #ff9b9b;
  background: rgba(255, 90, 90, 0.14);
}

.cat-tab em.good {
  color: #7fd6b2;
  background: rgba(80, 200, 150, 0.12);
}

.cat-note {
  margin-left: auto;
  font-size: 11px;
  color: #6d8ea0;
}

.main-grid {
  display: grid;
  grid-template-columns: 330px minmax(0, 1fr) 300px;
  gap: 12px;
  align-items: start;
}

.panel {
  border-radius: 10px;
  border: 1px solid rgba(120, 170, 190, 0.16);
  background: linear-gradient(180deg, rgba(16, 40, 56, 0.82), rgba(9, 26, 38, 0.8));
  overflow: hidden;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 9px 12px;
  border-bottom: 1px solid rgba(120, 170, 190, 0.1);
}

.panel-title {
  font-size: 13px;
  font-weight: 600;
  color: #d9f0f8;
  letter-spacing: 0.4px;
}

.panel-hint {
  font-size: 10.5px;
  color: #6d8ea0;
}

.house-list {
  max-height: calc(100vh - 320px);
  overflow-y: auto;
  padding: 8px;
}

.unit {
  border-radius: 8px;
  border: 1px solid rgba(120, 170, 190, 0.16);
  background: rgba(14, 34, 48, 0.72);
  padding: 9px 10px;
  margin-bottom: 8px;
}

.unit.st-ALARM {
  border-color: rgba(255, 92, 92, 0.5);
  background: linear-gradient(180deg, rgba(90, 30, 34, 0.35), rgba(14, 34, 48, 0.75));
}

.unit.st-WARNING {
  border-color: rgba(240, 180, 70, 0.45);
  background: linear-gradient(180deg, rgba(80, 60, 20, 0.28), rgba(14, 34, 48, 0.75));
}

.unit-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.unit-name {
  font-size: 13px;
  font-weight: 600;
  color: #e6f5fa;
}

.status-pill {
  font-size: 11px;
  padding: 1px 7px;
  border-radius: 999px;
  color: #7fd6b2;
  background: rgba(80, 200, 150, 0.12);
  border: 1px solid rgba(80, 200, 150, 0.3);
  white-space: nowrap;
}

.status-pill.st-ALARM {
  color: #ff9b9b;
  background: rgba(255, 90, 90, 0.16);
  border-color: rgba(255, 90, 90, 0.4);
}

.status-pill.st-WARNING {
  color: #f5cd7a;
  background: rgba(240, 180, 70, 0.14);
  border-color: rgba(240, 180, 70, 0.38);
}

.unit-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 5px;
  font-size: 11px;
  color: #7c9cad;
}

.sp-cat {
  padding: 0 5px;
  border-radius: 3px;
  background: rgba(90, 150, 190, 0.16);
  color: #9fc6da;
}

.lock-tag {
  margin-left: auto;
  color: #f0b84a;
}

.unit-reason {
  margin-top: 5px;
  font-size: 11px;
  color: #b9d2de;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.unit-metrics {
  display: flex;
  gap: 16px;
  margin-top: 6px;
}

.metric {
  display: inline-flex;
  align-items: baseline;
  gap: 4px;
}

.metric em {
  font-style: normal;
  font-size: 10px;
  color: #7090a2;
}

.metric b {
  font-size: 16px;
  color: #dff4fb;
}

.metric small {
  font-size: 10px;
  color: #7090a2;
}

.unit-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 7px;
  padding-top: 6px;
  border-top: 1px dashed rgba(120, 170, 190, 0.12);
  font-size: 11px;
  color: #6d8ea0;
}

.unit-acts {
  display: inline-flex;
  gap: 8px;
}

.unit-acts a {
  color: #64c8e0;
  text-decoration: none;
}

.unit-acts a:hover {
  color: #9fe6f5;
}

.unit.compact {
  opacity: 0.82;
  padding: 7px 10px;
}

.normal-fold {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  margin: 4px 0 8px;
  border-radius: 8px;
  border: 1px dashed rgba(120, 170, 190, 0.22);
  background: rgba(14, 34, 48, 0.45);
  color: #8fb0c0;
  font-size: 12px;
  cursor: pointer;
}

.normal-fold:hover {
  border-color: rgba(80, 200, 200, 0.35);
  color: #c8e6f0;
}

.fold-act {
  color: #64c8e0;
}

.all-clear {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 12px;
  margin-bottom: 8px;
  border-radius: 8px;
  border: 1px solid rgba(80, 200, 150, 0.28);
  background: rgba(30, 80, 60, 0.18);
}

.all-clear b {
  font-size: 13px;
  color: #7fd6b2;
}

.all-clear span {
  font-size: 11px;
  color: #7c9cad;
}

.mid-col {
  display: grid;
  gap: 12px;
}

.trend-panel .chart {
  height: 268px;
}

.log-list {
  max-height: 236px;
  overflow-y: auto;
  padding: 4px 10px 8px;
}

.log {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 2px;
  border-bottom: 1px dashed rgba(120, 170, 190, 0.1);
  font-size: 11.5px;
}

.log:last-child {
  border-bottom: none;
}

.log-time {
  flex: none;
  color: #6d8ea0;
}

.log-house {
  flex: none;
  color: #9fc6da;
  max-width: 90px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.log-text {
  flex: 1;
  min-width: 0;
  color: #c4dbe6;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.log-result {
  flex: none;
  font-size: 10.5px;
  padding: 1px 6px;
  border-radius: 999px;
  color: #7fd6b2;
  background: rgba(80, 200, 150, 0.12);
}

.log-result.bad {
  color: #ff9b9b;
  background: rgba(255, 90, 90, 0.14);
}

.log-result.warn {
  color: #f5cd7a;
  background: rgba(240, 180, 70, 0.14);
}

.right-col {
  display: grid;
  gap: 12px;
}

.donut-panel .donut {
  height: 218px;
}

.alarm-list {
  max-height: 300px;
  overflow-y: auto;
  padding: 8px;
}

.alarm {
  padding: 8px 9px;
  margin-bottom: 7px;
  border-radius: 7px;
  border: 1px solid rgba(255, 120, 120, 0.18);
  background: rgba(70, 24, 30, 0.22);
}

.alarm:last-child {
  margin-bottom: 0;
}

.alarm-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.alarm-time {
  font-size: 10.5px;
  color: #7c9cad;
}

.alarm-msg {
  margin-top: 5px;
  font-size: 12px;
  color: #f0d5d8;
  line-height: 1.45;
}

.alarm-house {
  margin-top: 3px;
  font-size: 10.5px;
  color: #9a7d84;
}

.empty {
  padding: 18px 10px;
  text-align: center;
  font-size: 11.5px;
  color: #6d8ea0;
}

.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
}

@media (max-width: 1360px) {
  .main-grid {
    grid-template-columns: 300px minmax(0, 1fr) 270px;
  }
}

@media (max-width: 1100px) {
  .main-grid {
    grid-template-columns: 1fr;
  }

  .kpis {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .house-list {
    max-height: 420px;
  }
}
</style>
