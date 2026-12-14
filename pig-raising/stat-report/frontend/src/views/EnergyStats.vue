<template>
  <div class="page">
    <div class="filter-bar">
      <div class="filter-item">
        <span class="label">养殖分类</span>
        <el-select v-model="category" style="width: 140px">
          <el-option v-for="c in CATEGORIES" :key="c.key" :value="c.key" :label="c.name" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="label">统计周期</span>
        <el-radio-group v-model="days" size="small">
          <el-radio-button :value="7">近 7 天</el-radio-button>
          <el-radio-button :value="14">近 14 天</el-radio-button>
        </el-radio-group>
      </div>
      <div class="spacer" />
      <span class="price-note">
        <el-icon><InfoFilled /></el-icon>
        计价口径：电 0.68 元/kWh · 水 4.20 元/m³
      </span>
      <el-button :icon="Download" @click="exportEnergy">导出能耗台账</el-button>
    </div>

    <div class="grid grid--kpi">
      <KpiCard label="总用电量" :value="total.electric" unit="kWh" icon="Lightning" tone="blue" :sub="`日均 ${avgElectric} kWh`" :trend="total.electricChain" />
      <KpiCard label="总用水量" :value="total.water" unit="m³" icon="Drizzling" tone="violet" :sub="`日均 ${avgWater} m³`" />
      <KpiCard label="折算费用" :value="total.cost" unit="元" icon="Money" tone="amber" :sub="`较上周期 ${total.costChainText}`" />
      <KpiCard label="单位存栏能耗" :value="total.perHead" :unit="perHeadUnit" icon="Histogram" tone="green" :sub="`按${cat.unitWord}存栏折算`" />
      <KpiCard label="能耗高峰日" :value="peakDay.date" unit="" icon="DataLine" tone="red" :sub="`当日 ${peakDay.electric} kWh`" />
    </div>

    <div class="grid grid--left-right">
      <PanelCard :title="`近 ${days} 日能耗趋势`" :desc="`${cat.name}分项用电堆叠展示，折线为折算费用`">
        <BaseChart :option="trendOption" height="320px" />
      </PanelCard>
      <PanelCard title="分项能耗构成" :desc="`统计周期内合计 ${total.electric} kWh`">
        <BaseChart :option="pieOption" height="208px" />
        <div class="legend-list">
          <div v-for="item in pieItems" :key="item.key" class="legend-row">
            <span class="dot" :style="{ background: item.color }" />
            <span class="name">{{ item.name }}</span>
            <span class="num">{{ item.value }} kWh</span>
            <span class="pct">{{ item.pct }}%</span>
          </div>
        </div>
      </PanelCard>
    </div>

    <div class="grid grid--2">
      <PanelCard title="各监测单元能耗对比" :desc="`${cat.name} · 按统计周期内总用电量降序`">
        <BaseChart :option="unitOption" height="292px" />
      </PanelCard>
      <PanelCard :title="`日间温度与${items[0].name}能耗关联`" :desc="`取每日 12—16 时${tempLabel}，与主要能耗设备对照分析`">
        <BaseChart :option="relOption" height="292px" />
      </PanelCard>
    </div>

    <PanelCard title="监测单元能耗明细" desc="分项用电、用水与环比变化" flat>
      <el-table :data="unitRows" height="320" :header-cell-style="{ background: '#f7fafb', color: '#4a6675' }">
        <el-table-column label="监测单元" width="200">
          <template #default="{ row }">
            <span class="unit-cell"><b>{{ row.id }}</b>{{ row.name }}<i class="sp">{{ row.species }}</i></span>
          </template>
        </el-table-column>
        <el-table-column label="存栏 / 规模" width="120" align="right">
          <template #default="{ row }">
            <span class="num">{{ row.scale.toLocaleString() }} {{ row.scaleUnit }}</span>
          </template>
        </el-table-column>
        <el-table-column v-for="it in items" :key="it.key" :label="it.name" width="98" align="right">
          <template #default="{ row }"><span class="num">{{ row[it.key] }}</span></template>
        </el-table-column>
        <el-table-column label="合计用电(kWh)" width="124" align="right">
          <template #default="{ row }"><span class="num strong">{{ row.electric }}</span></template>
        </el-table-column>
        <el-table-column label="用水(m³)" width="104" align="right">
          <template #default="{ row }"><span class="num">{{ row.water }}</span></template>
        </el-table-column>
        <el-table-column label="折算费用(元)" width="120" align="right">
          <template #default="{ row }"><span class="num">{{ row.cost }}</span></template>
        </el-table-column>
        <el-table-column label="环比" min-width="96" align="right">
          <template #default="{ row }">
            <span class="chain" :class="row.chain && row.chain.up ? 'is-up' : 'is-down'">
              {{ row.chain ? `${row.chain.up ? '+' : ''}${row.chain.value}%` : '—' }}
            </span>
          </template>
        </el-table-column>
      </el-table>
    </PanelCard>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, InfoFilled } from '@element-plus/icons-vue'
import KpiCard from '../components/KpiCard.vue'
import PanelCard from '../components/PanelCard.vue'
import BaseChart from '../components/BaseChart.vue'
import {
  CATEGORIES,
  CATEGORY_MAP,
  ENERGY_ITEMS,
  UNIT_MAP,
  dayStart,
  energy,
  energyByDay,
  energyByUnit,
  fmtTime,
  ringRatio,
  series
} from '../mock/data'
import { currentCategory } from '../store/ui'
import { areaGradient, baseTooltip, catAxis, grid, hex2rgba, itemTooltip, legendStyle, valAxis } from '../utils/theme'
import { exportExcel } from '../utils/excel'

const category = ref(currentCategory.value || 'livestock')
const days = ref(7)

watch(currentCategory, (v) => {
  if (v) category.value = v
})

const cat = computed(() => CATEGORY_MAP[category.value])
const items = computed(() => ENERGY_ITEMS[category.value])
const tempKey = computed(() => (category.value === 'aquatic' ? 'waterTemp' : 'airTemp'))
const tempLabel = computed(() => (category.value === 'aquatic' ? '水温' : '空气温度'))
const perHeadUnit = computed(() => (category.value === 'aquatic' ? 'kWh/百尾·日' : category.value === 'planting' ? 'kWh/百株·日' : 'kWh/百头·日'))

const dayRows = computed(() => energyByDay(days.value, category.value))
const unitRows = computed(() => energyByUnit(days.value, category.value))

/* --------------------------- 汇总 --------------------------- */

const total = computed(() => {
  const electric = Number(dayRows.value.reduce((s, d) => s + d.electric, 0).toFixed(1))
  const water = Number(dayRows.value.reduce((s, d) => s + d.water, 0).toFixed(1))
  const cost = Number(dayRows.value.reduce((s, d) => s + d.cost, 0).toFixed(2))
  const scale = unitRows.value.reduce((s, r) => s + r.scale, 0)
  const perHead = Number((electric / days.value / Math.max(1, scale / 100)).toFixed(2))

  const today = dayStart(Date.now())
  const from = today - (days.value - 1) * 86400000
  const prev = energy.filter((r) => r.category === category.value && r.day < from && r.day >= from - days.value * 86400000)
  const prevElectric = prev.reduce((s, r) => s + r.electric, 0)
  const prevCost = prev.reduce((s, r) => s + r.cost, 0)
  const ec = ringRatio(electric, prevElectric)
  const cc = ringRatio(cost, prevCost)
  return {
    electric,
    water,
    cost,
    perHead,
    electricChain: ec ? ec.value : 0,
    costChainText: cc ? `${cc.value > 0 ? '+' : ''}${cc.value}%` : '—'
  }
})

const avgElectric = computed(() => Number((total.value.electric / days.value).toFixed(1)))
const avgWater = computed(() => Number((total.value.water / days.value).toFixed(1)))
const peakDay = computed(() => dayRows.value.reduce((a, b) => (b.electric > a.electric ? b : a), dayRows.value[0]))

/** 分项能耗合计与占比（右侧图例列表使用） */
const pieItems = computed(() => {
  const sum = dayRows.value.reduce((s, d) => s + d.electric, 0) || 1
  return items.value.map((it) => {
    const value = Number(dayRows.value.reduce((s, d) => s + d[it.key], 0).toFixed(1))
    return { ...it, value, pct: ((value / sum) * 100).toFixed(1) }
  })
})

/* --------------------------- 趋势 --------------------------- */

const trendOption = computed(() => ({
  tooltip: baseTooltip(),
  legend: { ...legendStyle, top: 0 },
  grid: { ...grid, top: 40 },
  xAxis: catAxis(dayRows.value.map((d) => d.date)),
  yAxis: [
    valAxis({ name: 'kWh', nameTextStyle: { color: '#9aadb9', fontSize: 11 } }),
    valAxis({ name: '元', nameTextStyle: { color: '#9aadb9', fontSize: 11 }, splitLine: { show: false } })
  ],
  series: [
    ...items.value.map((it, i, arr) => ({
      name: it.name,
      type: 'bar',
      stack: 'electric',
      barWidth: 22,
      data: dayRows.value.map((d) => d[it.key]),
      itemStyle: { color: it.color, borderRadius: i === arr.length - 1 ? [4, 4, 0, 0] : 0 }
    })),
    {
      name: '折算费用',
      type: 'line',
      yAxisIndex: 1,
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      data: dayRows.value.map((d) => Math.round(d.cost)),
      lineStyle: { width: 2, color: '#16323f' },
      itemStyle: { color: '#16323f', borderColor: '#fff', borderWidth: 2 }
    }
  ]
}))

/* --------------------------- 构成 --------------------------- */

const pieOption = computed(() => {
  const sum = pieItems.value.reduce((s, d) => s + d.value, 0)
  return {
    tooltip: itemTooltip({ formatter: '{b}<br/>{c} kWh（{d}%）' }),
    series: [
      {
        type: 'pie',
        radius: ['60%', '80%'],
        center: ['50%', '50%'],
        itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 4 },
        label: {
          show: true,
          position: 'center',
          formatter: `{a|${sum.toFixed(0)}}\n{b|kWh}`,
          rich: {
            a: { fontSize: 21, fontWeight: 700, color: '#16323f', lineHeight: 26 },
            b: { fontSize: 11, color: '#93a7b4', lineHeight: 15 }
          }
        },
        labelLine: { show: false },
        data: pieItems.value.map((d) => ({ name: d.name, value: d.value, itemStyle: { color: d.color } }))
      }
    ]
  }
})

/* --------------------------- 单元对比 --------------------------- */

const unitOption = computed(() => {
  const rows = [...unitRows.value].sort((a, b) => a.electric - b.electric)
  return {
    tooltip: baseTooltip(),
    legend: { ...legendStyle, top: 0 },
    grid: { ...grid, top: 36, left: 4, right: 60 },
    xAxis: valAxis(),
    yAxis: catAxis(rows.map((r) => `${r.id} ${r.name}`), {
      axisLine: { show: false },
      axisLabel: { color: '#5c7484', fontSize: 11.5, width: 100, overflow: 'truncate' }
    }),
    series: items.value.map((it, i, arr) => ({
      name: it.name,
      type: 'bar',
      stack: 'e',
      barWidth: 15,
      data: rows.map((r) => r[it.key]),
      itemStyle: { color: it.color, borderRadius: i === arr.length - 1 ? [0, 5, 5, 0] : 0 },
      label:
        i === arr.length - 1
          ? { show: true, position: 'right', formatter: (p) => `${rows[p.dataIndex].electric}`, fontSize: 11, color: '#4a6675', fontWeight: 600 }
          : { show: false }
    }))
  }
})

/* --------------------------- 相关性 --------------------------- */

const relOption = computed(() => {
  const key = tempKey.value
  const noonTemp = dayRows.value.map((d) => {
    const start = new Date(d.day).getTime() + 12 * 3600000
    const end = new Date(d.day).getTime() + 16 * 3600000
    let sum = 0
    let n = 0
    Object.keys(series)
      .filter((id) => UNIT_MAP[id].category === category.value)
      .forEach((id) => {
        series[id][key].forEach((p) => {
          if (p.t >= start && p.t < end) {
            sum += p.v
            n += 1
          }
        })
      })
    return n ? Number((sum / n).toFixed(1)) : 0
  })

  const temps = noonTemp.filter(Boolean)
  const lo = Math.floor(Math.min(...temps) - 1)
  const hi = Math.ceil(Math.max(...temps) + 1)

  return {
    tooltip: baseTooltip(),
    legend: { ...legendStyle, top: 0 },
    grid: { ...grid, top: 40 },
    xAxis: catAxis(dayRows.value.map((d) => d.date)),
    yAxis: [
      valAxis({ name: '℃', nameTextStyle: { color: '#9aadb9', fontSize: 11 }, min: lo, max: hi }),
      valAxis({ name: 'kWh', nameTextStyle: { color: '#9aadb9', fontSize: 11 }, splitLine: { show: false } })
    ],
    series: [
      {
        name: `日间${tempLabel.value}（12—16 时）`,
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        data: noonTemp,
        lineStyle: { width: 2.4, color: '#f25c54' },
        itemStyle: { color: '#f25c54', borderColor: '#fff', borderWidth: 2 },
        areaStyle: { color: areaGradient('#f25c54', 0.18) }
      },
      {
        name: items.value[0].name,
        type: 'bar',
        yAxisIndex: 1,
        barWidth: 18,
        data: dayRows.value.map((d) => Math.round(d[items.value[0].key])),
        itemStyle: { color: hex2rgba('#2f7fe0', 0.35), borderRadius: [4, 4, 0, 0] }
      }
    ]
  }
})

/* --------------------------- 导出 ------------------------- */

function exportEnergy() {
  const from = dayStart(Date.now()) - (days.value - 1) * 86400000
  const rows = energy.filter((r) => r.category === category.value && r.day >= from)
  if (!rows.length) return ElMessage.warning('当前周期无能耗数据')
  const labels = items.value.map((it) => `${it.name}(kWh)`)
  exportExcel(
    `能耗台账_${cat.value.short}_${fmtTime(Date.now()).slice(0, 10)}`,
    ['日期', '分类', '单元编号', '单元名称', '品种', ...labels, '合计用电(kWh)', '用水(m³)', '折算费用(元)'],
    rows.map((r) => [
      r.date,
      cat.value.name,
      r.unitId,
      r.unitName,
      r.species,
      ...items.value.map((it) => r[it.key]),
      r.electric,
      r.water,
      r.cost
    ]),
    '能耗台账'
  )
  ElMessage.success(`已导出 ${rows.length} 条能耗记录`)
}
</script>

<style scoped>
.price-note {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: #9aadb9;
}

.legend-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 8px;
  padding-top: 10px;
  border-top: 1px dashed #eef2f6;
}

.legend-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: #5c7484;
}

.legend-row .dot {
  width: 8px;
  height: 8px;
  border-radius: 3px;
}

.legend-row .name {
  flex: 1;
}

.legend-row .num {
  color: #25414f;
  font-weight: 600;
}

.legend-row .pct {
  width: 46px;
  text-align: right;
  color: #93a7b4;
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

.strong {
  font-weight: 700;
  color: #16323f;
}

.chain.is-up {
  color: #e05252;
  font-weight: 600;
}

.chain.is-down {
  color: #14a06b;
  font-weight: 600;
}
</style>
