<template>
  <div class="page">
    <!-- 筛选 -->
    <div class="filter-bar">
      <div class="filter-item">
        <span class="label">监测单元</span>
        <el-select v-model="unitId" style="width: 210px">
          <el-option-group v-for="c in CATEGORIES" :key="c.key" :label="c.name">
            <el-option v-for="u in unitsOf(c.key)" :key="u.id" :label="`${u.id} ${u.name}（${u.species}）`" :value="u.id" />
          </el-option-group>
        </el-select>
      </div>
      <div class="filter-item">
        <span class="label">指标</span>
        <el-radio-group v-model="metricKey" size="small">
          <el-radio-button v-for="m in metrics" :key="m.key" :value="m.key">{{ m.name }}</el-radio-button>
        </el-radio-group>
      </div>
      <div class="spacer" />
      <div class="filter-item">
        <el-radio-group v-model="rangeKey" size="small">
          <el-radio-button value="24h">近 24 小时</el-radio-button>
          <el-radio-button value="3d">近 3 天</el-radio-button>
          <el-radio-button value="7d">近 7 天</el-radio-button>
        </el-radio-group>
      </div>
      <el-button :icon="Download" @click="exportTrend">导出趋势数据</el-button>
    </div>

    <!-- 趋势主图 + 统计 -->
    <div class="grid grid--left-right">
      <PanelCard :title="`${unit.name} · ${metric.name}趋势与超标区间`" :desc="`适宜区间 ${metric.min} ~ ${metric.max} ${metric.unit}，红色背景标注连续超标时段`">
        <template #extra>
          <span class="legend-note"><i class="box" />超标区间</span>
          <span class="legend-note"><i class="bar" />阈值线</span>
        </template>
        <BaseChart :option="trendOption" height="352px" />
      </PanelCard>

      <div class="side-col">
        <PanelCard title="区间统计" desc="基于当前筛选条件">
          <div class="mini-stats">
            <div class="mini-stat">
              <div class="k">平均值</div>
              <div class="v num">{{ stat.avg }}<small>{{ metric.unit }}</small></div>
            </div>
            <div class="mini-stat">
              <div class="k">最大值</div>
              <div class="v num">{{ stat.max }}<small>{{ metric.unit }}</small></div>
            </div>
            <div class="mini-stat">
              <div class="k">最小值</div>
              <div class="v num">{{ stat.min }}<small>{{ metric.unit }}</small></div>
            </div>
            <div class="mini-stat">
              <div class="k">达标率</div>
              <div class="v num" :class="stat.rate >= 95 ? 'text-down' : 'text-up'">{{ stat.rate }}<small>%</small></div>
            </div>
            <div class="mini-stat">
              <div class="k">超标次数</div>
              <div class="v num">{{ overRuns.length }}<small>次</small></div>
            </div>
            <div class="mini-stat">
              <div class="k">累计超标</div>
              <div class="v num">{{ overMinutes }}<small>分钟</small></div>
            </div>
          </div>
        </PanelCard>

        <PanelCard title="环比对比" :desc="`${rangeLabel} vs 上一周期（${unit.name}）`">
          <div class="ring-list">
            <div v-for="r in ringRows" :key="r.key" class="ring-row">
              <span class="name">{{ r.name }}</span>
              <span class="cur num">{{ r.cur }}<small>{{ r.unit }}</small></span>
              <span class="delta" :class="r.chain === 0 ? 'is-flat' : r.chain > 0 ? 'is-up' : 'is-down'">
                <el-icon v-if="r.chain !== 0"><component :is="r.chain > 0 ? 'Top' : 'Bottom'" /></el-icon>
                {{ r.chain > 0 ? '+' : '' }}{{ r.chain }}%
              </span>
            </div>
          </div>
        </PanelCard>
      </div>
    </div>

    <!-- 对比分析 -->
    <div class="grid grid--3">
      <PanelCard :title="`各${cat.unitWord}综合达标率`" :desc="`${cat.name} · 六项指标加权平均`">
        <BaseChart :option="unitRateOption" height="238px" />
      </PanelCard>
      <PanelCard title="各指标达标率" :desc="`${unit.name} · ${rangeLabel}`">
        <BaseChart :option="metricRateOption" height="238px" />
      </PanelCard>
      <PanelCard title="超标时段分布" desc="按小时统计超标发生次数">
        <BaseChart :option="hourOption" height="238px" />
      </PanelCard>
    </div>

    <!-- 智能洞察 -->
    <PanelCard title="数据洞察" desc="系统根据统计结果自动生成的分析结论">
      <div class="insight">
        <div class="insight__icon"><el-icon><Opportunity /></el-icon></div>
        <div class="insight__body">
          <p v-for="(t, i) in insights" :key="i">{{ t }}</p>
        </div>
      </div>
    </PanelCard>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import PanelCard from '../components/PanelCard.vue'
import BaseChart from '../components/BaseChart.vue'
import {
  CATEGORIES,
  CATEGORY_MAP,
  METRIC_MAP,
  STEP,
  UNITS,
  UNIT_MAP,
  describe,
  fmtTime,
  metricsOf,
  passRate,
  ringRatio,
  series
} from '../mock/data'
import { currentCategory } from '../store/ui'
import { areaGradient, baseTooltip, catAxis, grid, hex2rgba, legendStyle, valAxis } from '../utils/theme'
import { exportExcel } from '../utils/excel'

const NOW = Date.now()
const unitsOf = (catKey) => UNITS.filter((u) => u.category === catKey)

const unitId = ref(currentCategory.value ? unitsOf(currentCategory.value)[0].id : 'L01')
const metricKey = ref(metricsOf(unitId.value)[0].key)
const rangeKey = ref('7d')

watch(currentCategory, (v) => {
  if (v) unitId.value = unitsOf(v)[0].id
})
watch(unitId, (id) => {
  metricKey.value = metricsOf(id)[0].key
})

const unit = computed(() => UNIT_MAP[unitId.value])
const cat = computed(() => CATEGORY_MAP[unit.value.category])
const metrics = computed(() => metricsOf(unitId.value))
const metric = computed(() => METRIC_MAP[metricKey.value])

const rangeMs = computed(() => ({ '24h': 86400000, '3d': 3 * 86400000, '7d': 7 * 86400000 }[rangeKey.value]))
const rangeLabel = computed(() => ({ '24h': '近 24 小时', '3d': '近 3 天', '7d': '近 7 天' }[rangeKey.value]))
const from = computed(() => NOW - rangeMs.value)

const isOver = (m, v) => (m.dir === 'low' ? v < m.min : v > m.max)

/* --------------------------- 主趋势 --------------------------- */

const points = computed(() => series[unitId.value][metricKey.value].filter((p) => p.t >= from.value && p.t <= NOW))

const overRuns = computed(() => {
  const m = metric.value
  const runs = []
  let cur = null
  points.value.forEach((p) => {
    if (isOver(m, p.v)) {
      if (!cur) cur = { start: p.t, end: p.t, peak: p.v }
      else {
        cur.end = p.t
        if (m.dir === 'low' ? p.v < cur.peak : p.v > cur.peak) cur.peak = p.v
      }
    } else if (cur) {
      runs.push(cur)
      cur = null
    }
  })
  if (cur) runs.push(cur)
  return runs.filter((r) => r.end > r.start)
})

const overMinutes = computed(() => overRuns.value.reduce((s, r) => s + (r.end - r.start) / 60000 + STEP / 60000, 0))
const stat = computed(() => describe(points.value.map((p) => ({ value: p.v })), metricKey.value))

const trendOption = computed(() => {
  const m = metric.value
  const pts = points.value
  const longest = [...overRuns.value.keys()]
    .sort((a, b) => overRuns.value[b].end - overRuns.value[b].start - (overRuns.value[a].end - overRuns.value[a].start))
    .slice(0, 2)
  const labeled = new Set(longest)
  const areas = overRuns.value.map((r, i) => [{ xAxis: r.start }, { xAxis: r.end, label: { show: labeled.has(i) } }])
  const shortRange = rangeMs.value <= 86400000

  return {
    tooltip: baseTooltip({
      formatter: (params) => {
        const p = params[0]
        const d = new Date(p.value[0])
        const over = isOver(m, p.value[1])
        return `<div style="font-size:12px;color:#93a7b4">${fmtTime(d.getTime())}</div>
          <div style="margin-top:4px;font-size:13px;font-weight:600;color:#16323f">${unit.value.name} · ${m.name}
          <span style="color:${over ? '#f0433c' : '#14a06b'}">${p.value[1]} ${m.unit}</span></div>
          <div style="font-size:11px;color:#9aadb9;margin-top:2px">适宜区间 ${m.min} ~ ${m.max} ${m.unit}</div>`
      }
    }),
    grid: { ...grid, top: 30, right: 26 },
    xAxis: {
      type: 'time',
      boundaryGap: false,
      axisLine: { lineStyle: { color: '#e6ecf2' } },
      axisTick: { show: false },
      splitLine: { show: false },
      axisLabel: {
        color: '#8aa0ae',
        fontSize: 11,
        formatter: (v) => {
          const d = new Date(v)
          const hh = String(d.getHours()).padStart(2, '0')
          const mi = String(d.getMinutes()).padStart(2, '0')
          return shortRange ? `${hh}:${mi}` : `${d.getMonth() + 1}/${d.getDate()} ${hh}:00`
        }
      }
    },
    yAxis: valAxis({
      name: m.unit,
      nameTextStyle: { color: '#9aadb9', fontSize: 11, padding: [0, 0, 0, -10] },
      scale: true
    }),
    series: [
      {
        name: m.name,
        type: 'line',
        data: pts.map((p) => [p.t, p.v]),
        smooth: true,
        symbol: 'none',
        lineStyle: { width: 2.2, color: m.color },
        itemStyle: { color: m.color },
        areaStyle: { color: areaGradient(m.color, 0.1) },
        markLine: {
          silent: true,
          symbol: 'none',
          lineStyle: { type: 'dashed', color: '#f0433c', width: 1.2 },
          label: { formatter: m.dir === 'low' ? '下限 {c}' : '上限 {c}', color: '#d0483f', fontSize: 10, position: 'insideEndTop' },
          data: [{ yAxis: m.dir === 'low' ? m.min : m.max }]
        },
        markArea: {
          silent: true,
          itemStyle: { color: 'rgba(240, 67, 60, 0.16)' },
          label: { show: false, position: 'top', color: '#d0483f', fontSize: 10, formatter: '超标' },
          data: areas
        }
      }
    ]
  }
})

/* --------------------------- 环比 --------------------------- */

const ringRows = computed(() => {
  const span = rangeMs.value
  const start = NOW - span
  return metrics.value.map((m) => {
    const all = series[unitId.value][m.key]
    const curPts = all.filter((p) => p.t > start)
    const prevPts = all.filter((p) => p.t <= start && p.t > start - span)
    const avg = (arr) => (arr.length ? arr.reduce((s, p) => s + p.v, 0) / arr.length : 0)
    const cur = Number(avg(curPts).toFixed(m.decimals))
    const prev = avg(prevPts)
    const chain = ringRatio(cur, prev)
    return { key: m.key, name: m.name, unit: m.unit, cur, chain: chain ? chain.value : 0 }
  })
})

/* --------------------------- 对比图 --------------------------- */

const unitRateOption = computed(() => {
  const rows = unitsOf(unit.value.category)
    .map((u) => {
      const vals = metricsOf(u.id).map((m) => passRate(series[u.id][m.key].filter((p) => p.t >= from.value), m))
      return { name: u.id, value: Number((vals.reduce((s, v) => s + v, 0) / vals.length).toFixed(2)) }
    })
    .sort((a, b) => a.value - b.value)

  return {
    tooltip: baseTooltip({ formatter: (p) => `${p[0].name} 综合达标率 ${p[0].value}%` }),
    grid: { left: 4, right: 52, top: 10, bottom: 4, containLabel: true },
    xAxis: valAxis({ max: 100, axisLabel: { show: false }, splitLine: { show: false } }),
    yAxis: catAxis(rows.map((r) => r.name), { axisLine: { show: false }, axisLabel: { color: '#5c7484', fontSize: 12 } }),
    series: [
      {
        type: 'bar',
        barWidth: 12,
        data: rows.map((r) => ({
          value: r.value,
          itemStyle: { color: r.value >= 97 ? '#14a06b' : r.value >= 94 ? '#f5a524' : '#f0433c', borderRadius: 6 }
        })),
        label: { show: true, position: 'right', formatter: '{c}%', fontSize: 11, color: '#4a6675', fontWeight: 600 },
        showBackground: true,
        backgroundStyle: { color: '#f1f5f8', borderRadius: 6 }
      }
    ]
  }
})

const metricRateOption = computed(() => {
  const data = metrics.value.map((m) => ({
    name: m.name,
    value: passRate(series[unitId.value][m.key].filter((p) => p.t >= from.value), m),
    color: m.color
  }))
  return {
    tooltip: baseTooltip({ formatter: (p) => `${p[0].name} 达标率 ${p[0].value}%` }),
    grid: { ...grid, top: 16, left: 4, right: 8 },
    xAxis: catAxis(data.map((d) => d.name), { axisLabel: { color: '#5c7484', fontSize: 10.5, interval: 0 } }),
    yAxis: valAxis({ min: 80, max: 100, axisLabel: { formatter: '{value}%' } }),
    series: [
      {
        type: 'bar',
        barWidth: 18,
        data: data.map((d) => ({ value: d.value, itemStyle: { color: hex2rgba(d.color, 0.85), borderRadius: [5, 5, 0, 0] } })),
        label: { show: true, position: 'top', formatter: '{c}%', fontSize: 9.5, color: '#5c7484' }
      }
    ]
  }
})

const hourOption = computed(() => {
  const m = metric.value
  const counts = Array(24).fill(0)
  points.value.forEach((p) => {
    if (isOver(m, p.v)) counts[new Date(p.t).getHours()] += 1
  })
  const max = Math.max(...counts, 1)
  return {
    tooltip: baseTooltip({ formatter: (p) => `${p[0].name} 时段超标 ${p[0].value} 次` }),
    grid: { ...grid, top: 16, left: 4, right: 8 },
    xAxis: catAxis(counts.map((_, i) => `${String(i).padStart(2, '0')}时`), {
      axisLabel: { color: '#8aa0ae', fontSize: 10, interval: 2 }
    }),
    yAxis: valAxis({ minInterval: 1 }),
    series: [
      {
        type: 'bar',
        barWidth: '55%',
        data: counts.map((v) => ({
          value: v,
          itemStyle: {
            color: v === 0 ? '#e7eef3' : v >= max * 0.66 ? '#f0433c' : v >= max * 0.33 ? '#f5a524' : '#14a06b',
            borderRadius: [4, 4, 0, 0]
          }
        }))
      }
    ]
  }
})

/* --------------------------- 洞察 --------------------------- */

const insights = computed(() => {
  const m = metric.value
  const hours = {}
  points.value.forEach((p) => {
    if (isOver(m, p.v)) {
      const h = new Date(p.t).getHours()
      hours[h] = (hours[h] || 0) + 1
    }
  })
  const topHours = Object.entries(hours)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 2)
    .map(([h]) => `${String(h).padStart(2, '0')}:00 前后`)

  const list = []
  if (overRuns.value.length) {
    list.push(
      `在${rangeLabel.value}内，${unit.value.name}（${unit.value.species}）的${m.name}共出现 ${overRuns.value.length} 段连续超标，累计 ${overMinutes.value} 分钟，达标率 ${stat.value.rate}%，超标时段主要集中在${topHours.join('与')}。`
    )
  } else {
    list.push(`在${rangeLabel.value}内，${unit.value.name}的${m.name}未出现连续超标，达标率 ${stat.value.rate}%，环境控制处于适宜区间。`)
  }

  const ring = ringRows.value.find((r) => r.key === m.key)
  if (ring) {
    const dir = ring.chain > 0 ? '上升' : ring.chain < 0 ? '下降' : '基本持平'
    list.push(
      `与上一周期相比，${m.name}平均值${dir === '基本持平' ? '基本持平' : `${dir} ${Math.abs(ring.chain)}%`}，当前均值 ${ring.cur}${m.unit}，波动幅度${Math.abs(ring.chain) > 10 ? '较大，建议核对传感器状态与控制策略' : '处于正常波动范围'}。`
    )
  }

  list.push(
    `${cat.value.name}的适宜区间为 ${m.min} ~ ${m.max}${m.unit}，建议在超标集中时段前 30 分钟提前启动${cat.value.key === 'aquatic' ? '增氧与换水' : cat.value.key === 'planting' ? '通风与灌溉' : '通风与降温'}，并将该单元的“连续超限次数”由 3 次调整为 2 次，以便异常更早被发现。`
  )
  return list
})

/* --------------------------- 导出 --------------------------- */

function exportTrend() {
  const m = metric.value
  if (!points.value.length) return ElMessage.warning('当前区间无数据')
  exportExcel(
    `环境趋势数据_${unitId.value}_${m.name}_${fmtTime(NOW).slice(0, 10)}`,
    ['采集时间', '监测单元', '品种', '指标', '数值', '单位', '适宜区间', '是否超标'],
    points.value.map((p) => [fmtTime(p.t), `${unitId.value} ${unit.value.name}`, unit.value.species, m.name, p.v, m.unit, `${m.min} ~ ${m.max}`, isOver(m, p.v) ? '超标' : '正常']),
    '趋势数据'
  )
  ElMessage.success(`已导出 ${points.value.length} 条趋势数据`)
}
</script>

<style scoped>
.legend-note {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11.5px;
  color: #7b93a2;
  margin-left: 10px;
}

.legend-note .box {
  width: 12px;
  height: 10px;
  border-radius: 2px;
  background: rgba(240, 67, 60, 0.18);
  border: 1px solid rgba(240, 67, 60, 0.35);
}

.legend-note .bar {
  width: 12px;
  height: 0;
  border-top: 2px dashed #f0433c;
}

.side-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.ring-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.ring-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 4px;
  border-bottom: 1px dashed #f1f5f8;
  font-size: 12.5px;
}

.ring-row:last-child {
  border-bottom: none;
}

.ring-row .name {
  width: 76px;
  color: #5c7484;
}

.ring-row .cur {
  flex: 1;
  color: #25414f;
  font-weight: 600;
}

.ring-row .cur small {
  margin-left: 2px;
  font-size: 10.5px;
  color: #9aadb9;
  font-weight: 400;
}

.ring-row .delta {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 11.5px;
  font-weight: 600;
}

.ring-row .delta.is-up { color: #e05252; }
.ring-row .delta.is-down { color: #14a06b; }
.ring-row .delta.is-flat { color: #9aadb9; }

.insight {
  display: flex;
  gap: 14px;
  background: linear-gradient(90deg, #f1faf5, #f8fbfd);
  border: 1px solid #e2f0e9;
  border-radius: 12px;
  padding: 14px 16px;
}

.insight__icon {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: #fff;
  color: #14a06b;
  font-size: 17px;
  box-shadow: 0 4px 12px rgba(20, 160, 107, 0.16);
  flex-shrink: 0;
}

.insight__body p {
  margin: 0 0 6px;
  font-size: 12.5px;
  line-height: 1.75;
  color: #3d5a68;
}

.insight__body p:last-child {
  margin-bottom: 0;
}
</style>
