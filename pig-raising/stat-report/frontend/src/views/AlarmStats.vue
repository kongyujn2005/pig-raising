<template>
  <div class="page">
    <div class="filter-bar">
      <div class="filter-item">
        <span class="label">养殖分类</span>
        <el-select v-model="category" style="width: 132px">
          <el-option value="all" label="全部分类" />
          <el-option v-for="c in CATEGORIES" :key="c.key" :value="c.key" :label="c.name" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="label">告警等级</span>
        <el-select v-model="levelFilter" style="width: 124px">
          <el-option :value="0" label="全部等级" />
          <el-option v-for="l in LEVELS" :key="l.key" :value="l.key" :label="l.name" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="label">处置状态</span>
        <el-select v-model="statusFilter" style="width: 124px">
          <el-option value="all" label="全部状态" />
          <el-option v-for="s in ALARM_STATUS" :key="s" :value="s" :label="s" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="label">监测单元</span>
        <el-select v-model="unitFilter" style="width: 190px">
          <el-option value="all" label="全部单元" />
          <el-option v-for="u in unitOptions" :key="u.id" :value="u.id" :label="`${u.id} ${u.name}`" />
        </el-select>
      </div>
      <div class="spacer" />
      <span class="pill pill--gray">统计范围：近 7 日</span>
      <el-button :icon="Download" @click="exportAlarms">导出告警台账</el-button>
    </div>

    <div class="grid grid--kpi">
      <KpiCard label="告警总数" :value="stats.total" unit="次" icon="Bell" tone="red" :sub="`日均 ${(stats.total / 7).toFixed(1)} 次`" />
      <KpiCard label="待处理" :value="stats.pending" unit="条" icon="Warning" tone="amber" sub="需在 30 分钟内响应" />
      <KpiCard label="闭环率" :value="stats.closeRate" unit="%" icon="CircleCheck" tone="green" sub="已解决 + 已归档占比" />
      <KpiCard label="平均处理时长" :value="stats.avgDuration" unit="分钟" icon="Timer" tone="blue" sub="处置效率较上周提升 6%" />
      <KpiCard label="误报率" :value="falseRate" unit="%" icon="CircleClose" tone="violet" :sub="`误报 ${stats.falseAlarm} 条`" />
    </div>

    <div class="grid grid--left-right">
      <PanelCard title="近 7 日告警趋势" desc="按等级堆叠，反映每日告警产生与集中程度">
        <template #extra>
          <el-radio-group v-model="trendMode" size="small">
            <el-radio-button value="level">按等级</el-radio-button>
            <el-radio-button value="total">总量</el-radio-button>
          </el-radio-group>
        </template>
        <BaseChart :option="trendOption" height="300px" />
      </PanelCard>
      <PanelCard title="等级与状态分布" desc="上方为等级构成，下方为处置状态统计">
        <BaseChart :option="levelOption" height="196px" />
        <div class="status-grid">
          <div v-for="s in stats.byStatus" :key="s.name" class="status-item">
            <span class="k">{{ s.name }}</span>
            <span class="v num">{{ s.count }}</span>
          </div>
        </div>
      </PanelCard>
    </div>

    <div class="grid grid--3">
      <PanelCard title="告警指标排行" desc="按触发次数降序（前 6 项）">
        <BaseChart :option="metricOption" height="238px" />
      </PanelCard>
      <PanelCard title="告警时段热力分布" desc="横轴为小时，纵轴为告警最多的 6 个单元">
        <BaseChart :option="heatOption" height="238px" />
      </PanelCard>
      <PanelCard title="平均处置时长" desc="各单元已处置告警的平均耗时（分钟）">
        <BaseChart :option="durationOption" height="238px" />
      </PanelCard>
    </div>

    <PanelCard title="告警明细" :desc="`当前筛选 ${filtered.length} 条记录，可按分类、等级与状态组合筛选`" flat>
      <template #extra>
        <el-tag v-if="stats.pending" type="danger" effect="light" size="small" round>待处理 {{ stats.pending }} 条需尽快响应</el-tag>
      </template>
      <el-table :data="filtered" height="368" :header-cell-style="{ background: '#f7fafb', color: '#4a6675' }">
        <el-table-column prop="id" label="告警编号" width="148">
          <template #default="{ row }"><span class="num muted">{{ row.id }}</span></template>
        </el-table-column>
        <el-table-column label="监测单元" width="208">
          <template #default="{ row }">
            <span class="unit-cell"><b>{{ row.unitId }}</b>{{ row.unitName }}<i class="sp">{{ row.species }}</i></span>
          </template>
        </el-table-column>
        <el-table-column prop="metricName" label="指标" width="100" />
        <el-table-column label="告警值 / 阈值" width="146" align="center">
          <template #default="{ row }">
            <span class="num value-over">{{ row.value }}</span>
            <span class="muted"> / {{ row.threshold }}{{ row.measure }}</span>
          </template>
        </el-table-column>
        <el-table-column label="等级" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="light" :type="LEVEL_MAP[row.level].tag" round>{{ LEVEL_MAP[row.level].name }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="time" label="发生时间" width="136" />
        <el-table-column label="持续" width="80" align="center">
          <template #default="{ row }"><span class="num">{{ row.handleMin }} 分</span></template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <span class="pill" :class="statusClass(row.status)">{{ row.status }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="handler" label="处理人" width="82" align="center" />
        <el-table-column label="处理时长" width="90" align="center">
          <template #default="{ row }"><span class="num">{{ row.duration ? row.duration + ' 分' : '—' }}</span></template>
        </el-table-column>
        <el-table-column prop="remark" label="处理说明" min-width="230" show-overflow-tooltip />
      </el-table>
    </PanelCard>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import PanelCard from '../components/PanelCard.vue'
import KpiCard from '../components/KpiCard.vue'
import BaseChart from '../components/BaseChart.vue'
import { ALARM_STATUS, CATEGORIES, LEVELS, LEVEL_MAP, UNITS, alarmStats, alarmTrend, alarms } from '../mock/data'
import { currentCategory } from '../store/ui'
import { baseTooltip, catAxis, grid, itemTooltip, legendStyle, valAxis } from '../utils/theme'
import { exportExcel } from '../utils/excel'

const category = ref(currentCategory.value || 'all')
watch(currentCategory, (v) => {
  category.value = v || 'all'
})

const levelFilter = ref(0)
const statusFilter = ref('all')
const unitFilter = ref('all')
const trendMode = ref('level')

const unitOptions = computed(() => UNITS.filter((u) => category.value === 'all' || u.category === category.value))

/** 当前分类范围内的告警 */
const scoped = computed(() => alarms.filter((a) => category.value === 'all' || a.category === category.value))
const stats = computed(() => alarmStats(scoped.value))
const falseRate = computed(() => (stats.value.total ? ((stats.value.falseAlarm / stats.value.total) * 100).toFixed(1) : '0.0'))

const filtered = computed(() =>
  scoped.value.filter((a) => {
    if (levelFilter.value && a.level !== levelFilter.value) return false
    if (statusFilter.value !== 'all' && a.status !== statusFilter.value) return false
    if (unitFilter.value !== 'all' && a.unitId !== unitFilter.value) return false
    return true
  })
)

const statusClass = (s) => ({ 待处理: 'pill--red', 处理中: 'pill--amber', 已解决: '', 已归档: 'pill--gray', 误报: 'pill--blue' }[s] || 'pill--gray')

/* --------------------------- 趋势 --------------------------- */

const trendOption = computed(() => {
  const data = alarmTrend(7, scoped.value)
  if (trendMode.value === 'total') {
    return {
      tooltip: baseTooltip(),
      grid: { ...grid, top: 20 },
      xAxis: catAxis(data.map((d) => d.date)),
      yAxis: valAxis({ minInterval: 1 }),
      series: [
        {
          name: '告警总数',
          type: 'bar',
          barWidth: 22,
          data: data.map((d) => d.total),
          itemStyle: { color: '#2f7fe0', borderRadius: [5, 5, 0, 0] },
          label: { show: true, position: 'top', color: '#5c7484', fontSize: 11 }
        },
        {
          name: '趋势',
          type: 'line',
          smooth: true,
          symbol: 'none',
          data: data.map((d) => d.total),
          lineStyle: { width: 2, color: '#14a06b' }
        }
      ]
    }
  }
  return {
    tooltip: baseTooltip(),
    legend: { ...legendStyle, top: 0 },
    grid: { ...grid, top: 38 },
    xAxis: catAxis(data.map((d) => d.date)),
    yAxis: valAxis({ minInterval: 1 }),
    series: [
      { key: 3, name: '一级告警', color: '#f0433c' },
      { key: 2, name: '二级预警', color: '#f5a524' },
      { key: 1, name: '三级提示', color: '#2f7fe0' }
    ].map((l, i, arr) => ({
      name: l.name,
      type: 'bar',
      stack: 'level',
      barWidth: 26,
      data: data.map((d) => d[`l${l.key}`]),
      itemStyle: { color: l.color, borderRadius: i === arr.length - 1 ? [4, 4, 0, 0] : 0 }
    }))
  }
})

/* --------------------------- 等级分布 --------------------------- */

const levelOption = computed(() => ({
  tooltip: itemTooltip({ formatter: '{b}<br/>{c} 条（{d}%）' }),
  series: [
    {
      type: 'pie',
      radius: ['54%', '76%'],
      center: ['50%', '50%'],
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 4 },
      label: {
        show: true,
        position: 'center',
        formatter: `{a|${stats.value.total}}\n{b|告警总数}`,
        rich: {
          a: { fontSize: 22, fontWeight: 700, color: '#16323f', lineHeight: 28 },
          b: { fontSize: 11, color: '#93a7b4', lineHeight: 16 }
        }
      },
      labelLine: { show: false },
      data: stats.value.byLevel.map((l) => ({ name: l.name, value: l.count, itemStyle: { color: l.color } }))
    }
  ]
}))

/* --------------------------- 指标排行 --------------------------- */

const metricOption = computed(() => {
  const rows = [...stats.value.byMetric].sort((a, b) => a.count - b.count).slice(-6)
  return {
    tooltip: baseTooltip({ formatter: (p) => `${p[0].name}：${p[0].value} 次` }),
    grid: { left: 4, right: 52, top: 10, bottom: 4, containLabel: true },
    xAxis: valAxis({ axisLabel: { show: false }, splitLine: { show: false }, minInterval: 1 }),
    yAxis: catAxis(rows.map((r) => r.name), { axisLine: { show: false }, axisLabel: { color: '#5c7484', fontSize: 12 } }),
    series: [
      {
        type: 'bar',
        barWidth: 13,
        data: rows.map((r) => ({ value: r.count, itemStyle: { color: r.color, borderRadius: 6 } })),
        label: { show: true, position: 'right', formatter: '{c} 次', fontSize: 11, color: '#4a6675', fontWeight: 600 },
        showBackground: true,
        backgroundStyle: { color: '#f1f5f8', borderRadius: 6 }
      }
    ]
  }
})

/* --------------------------- 时段热力图 --------------------------- */

const topUnits = computed(() => {
  const rows = [...stats.value.byUnit].filter((u) => u.count > 0).slice(0, 6)
  return rows.length ? rows : [...stats.value.byUnit].slice(0, 6)
})

const heatOption = computed(() => {
  const units = topUnits.value
  const matrix = Array.from({ length: 24 }, () => Array(units.length).fill(0))
  filtered.value.forEach((a) => {
    const h = new Date(a.t).getHours()
    const idx = units.findIndex((u) => u.id === a.unitId)
    if (idx >= 0) matrix[h][idx] += 1
  })
  const data = []
  matrix.forEach((col, h) => col.forEach((v, i) => data.push([h, i, v])))
  const max = Math.max(1, ...data.map((d) => d[2]))
  return {
    tooltip: itemTooltip({ formatter: (p) => `${units[p.value[1]].name} · ${p.value[0]} 时<br/>告警 ${p.value[2]} 次` }),
    grid: { left: 4, right: 12, top: 10, bottom: 48, containLabel: true },
    xAxis: {
      type: 'category',
      data: Array.from({ length: 24 }, (_, i) => String(i).padStart(2, '0')),
      splitArea: { show: true },
      axisLine: { lineStyle: { color: '#e6ecf2' } },
      axisTick: { show: false },
      axisLabel: { color: '#8aa0ae', fontSize: 10, interval: 2 }
    },
    yAxis: {
      type: 'category',
      data: units.map((u) => u.id),
      splitArea: { show: true },
      axisLine: { lineStyle: { color: '#e6ecf2' } },
      axisTick: { show: false },
      axisLabel: { color: '#8aa0ae', fontSize: 10.5 }
    },
    visualMap: {
      min: 0,
      max,
      calculable: false,
      orient: 'horizontal',
      left: 'center',
      bottom: 0,
      itemHeight: 60,
      itemWidth: 10,
      textStyle: { color: '#8aa0ae', fontSize: 10 },
      inRange: { color: ['#eef4f7', '#bfe5d6', '#6fc9a5', '#f5a524', '#f0433c'] }
    },
    series: [
      {
        type: 'heatmap',
        data,
        itemStyle: { borderColor: '#fff', borderWidth: 2, borderRadius: 3 },
        emphasis: { itemStyle: { shadowBlur: 8, shadowColor: 'rgba(13,43,38,.2)' } }
      }
    ]
  }
})

/* --------------------------- 处置时效 --------------------------- */

const durationOption = computed(() => {
  const rows = topUnits.value
    .map((u) => {
      const list = scoped.value.filter((a) => a.unitId === u.id && a.duration != null)
      const avg = list.length ? Math.round(list.reduce((s, a) => s + a.duration, 0) / list.length) : 0
      return { name: u.id, value: avg, count: list.length }
    })
    .sort((a, b) => a.value - b.value)

  return {
    tooltip: baseTooltip({ formatter: (p) => `${p[0].name} 平均 ${p[0].value} 分钟（${rows[p[0].dataIndex].count} 条已处置）` }),
    grid: { left: 4, right: 52, top: 12, bottom: 4, containLabel: true },
    xAxis: valAxis({ axisLabel: { formatter: '{value}m' } }),
    yAxis: catAxis(rows.map((r) => r.name), { axisLine: { show: false }, axisLabel: { color: '#5c7484', fontSize: 12 } }),
    series: [
      {
        type: 'bar',
        barWidth: 13,
        data: rows.map((r) => ({
          value: r.value,
          itemStyle: { color: r.value > 180 ? '#f0433c' : r.value > 160 ? '#f5a524' : '#14a06b', borderRadius: 6 }
        })),
        label: { show: true, position: 'right', formatter: '{c} 分钟', fontSize: 10.5, color: '#5c7484' }
      }
    ]
  }
})

/* --------------------------- 导出 --------------------------- */

function exportAlarms() {
  if (!filtered.value.length) return ElMessage.warning('当前筛选条件下无告警记录')
  exportExcel(
    `告警台账_${new Date().toISOString().slice(0, 10)}`,
    ['告警编号', '分类', '单元编号', '单元名称', '品种', '指标', '告警值', '阈值', '单位', '等级', '发生时间', '持续时长(分钟)', '状态', '处理人', '处理时长(分钟)', '处理说明'],
    filtered.value.map((a) => [a.id, a.categoryName, a.unitId, a.unitName, a.species, a.metricName, a.value, a.threshold, a.measure, a.levelName, a.time, a.handleMin, a.status, a.handler, a.duration ?? '', a.remark]),
    '告警台账'
  )
  ElMessage.success(`已导出 ${filtered.value.length} 条告警记录`)
}
</script>

<style scoped>
.status-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 6px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #eef2f6;
}

.status-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  background: #f7fafb;
  border-radius: 8px;
  padding: 6px 4px;
}

.status-item .k {
  font-size: 11px;
  color: #93a7b4;
}

.status-item .v {
  font-size: 15px;
  font-weight: 700;
  color: #16323f;
}

.unit-cell b {
  display: inline-block;
  min-width: 30px;
  color: #14a06b;
  font-weight: 600;
}

.unit-cell .sp {
  margin-left: 6px;
  font-style: normal;
  font-size: 11px;
  color: #9aadb9;
  background: #f1f5f8;
  border-radius: 4px;
  padding: 0 4px;
}

.value-over {
  font-weight: 700;
  color: #e05252;
}
</style>
