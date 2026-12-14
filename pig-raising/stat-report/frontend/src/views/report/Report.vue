<template>
  <div>
    <div class="page-card">
      <h3 class="page-title">统计报表</h3>
      <div class="page-toolbar">
        <el-date-picker
          v-model="range"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :shortcuts="shortcuts"
          @change="loadAll"
        />
        <el-button type="primary" :icon="Search" @click="loadAll">统计</el-button>
        <div style="flex: 1" />
        <span class="text-muted">库存总金额：{{ stockValue.totalAmount ?? 0 }} 元</span>
      </div>

      <el-row :gutter="12">
        <el-col :xs="12" :sm="6">
          <div class="stat-card">
            <div class="stat-label">报工总量</div>
            <div class="stat-value">{{ output.totalQty ?? 0 }}</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="stat-card">
            <div class="stat-label">良品数 / 不良数</div>
            <div class="stat-value">
              {{ output.goodQty ?? 0 }} / <span style="color: #f5222d">{{ output.badQty ?? 0 }}</span>
            </div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="stat-card">
            <div class="stat-label">良品率</div>
            <div class="stat-value" style="color: #00b96b">{{ output.passRate ?? 0 }} %</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="stat-card">
            <div class="stat-label">检验合格率</div>
            <div class="stat-value" style="color: #1f6feb">{{ quality.passRate ?? 0 }} %</div>
          </div>
        </el-col>
      </el-row>
    </div>

    <div class="page-card" style="margin-top: 12px">
      <el-tabs v-model="tab">
        <el-tab-pane label="产量统计" name="output">
          <div class="page-toolbar">
            <el-radio-group v-model="groupBy" @change="loadOutput">
              <el-radio-button label="day">按日</el-radio-button>
              <el-radio-button label="workshop">按车间</el-radio-button>
            </el-radio-group>
          </div>
          <div ref="outputChartRef" class="chart-box" />
          <el-table :data="output.rows || []" border size="small" style="margin-top: 12px">
            <el-table-column :label="groupBy === 'day' ? '日期' : '车间'" prop="name" min-width="140" />
            <el-table-column prop="total" label="报工总量" width="120" />
            <el-table-column prop="good" label="良品" width="110" />
            <el-table-column prop="bad" label="不良" width="110" />
            <el-table-column label="良品率" width="120">
              <template #default="{ row }">
                {{ row.total ? ((row.good / row.total) * 100).toFixed(1) : 0 }} %
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="质量分析" name="quality">
          <el-row :gutter="12">
            <el-col :xs="24" :md="12">
              <div ref="qualityChartRef" class="chart-box" />
            </el-col>
            <el-col :xs="24" :md="12">
              <el-table :data="quality.defectTypes || []" border size="small">
                <el-table-column prop="name" label="缺陷类型" min-width="150" />
                <el-table-column prop="qty" label="数量" width="110" />
              </el-table>
              <el-descriptions :column="2" border size="small" style="margin-top: 12px">
                <el-descriptions-item label="检验单数">{{ quality.inspectCount ?? 0 }}</el-descriptions-item>
                <el-descriptions-item label="检验数量">{{ quality.inspectQty ?? 0 }}</el-descriptions-item>
                <el-descriptions-item label="合格数量">{{ quality.qualifiedQty ?? 0 }}</el-descriptions-item>
                <el-descriptions-item label="不良数量">{{ quality.defectQty ?? 0 }}</el-descriptions-item>
              </el-descriptions>
            </el-col>
          </el-row>
        </el-tab-pane>

        <el-tab-pane label="设备报表" name="device">
          <el-table :data="deviceRows" border size="small">
            <el-table-column prop="deviceCode" label="设备编码" width="110" />
            <el-table-column prop="deviceName" label="设备名称" min-width="150" />
            <el-table-column prop="devType" label="类型" width="120" />
            <el-table-column prop="outputCount" label="采集产量" width="120" />
            <el-table-column label="运行率" min-width="160">
              <template #default="{ row }">
                <el-progress :percentage="Math.min(Number(row.runRate) || 0, 100)" :stroke-width="10" />
              </template>
            </el-table-column>
            <el-table-column prop="alarmCount" label="报警次数" width="110">
              <template #default="{ row }">
                <span :style="{ color: row.alarmCount > 0 ? '#f5222d' : '#303133' }">{{ row.alarmCount }}</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { reportApi } from '../../api'
import { useChart } from '../../utils/useChart'

const tab = ref('output')
const groupBy = ref('day')
const output = ref({})
const quality = ref({})
const deviceRows = ref([])
const stockValue = ref({})
const outputChartRef = ref(null)
const qualityChartRef = ref(null)
const outputChart = useChart(outputChartRef)
const qualityChart = useChart(qualityChartRef)

const today = new Date()
const start = new Date(today.getTime() - 6 * 86400000)
function toStr (date) {
  return date.toISOString().slice(0, 10)
}
const range = ref([toStr(start), toStr(today)])
const shortcuts = [
  {
    text: '最近 7 天',
    value: () => [new Date(Date.now() - 6 * 86400000), new Date()]
  },
  {
    text: '最近 30 天',
    value: () => [new Date(Date.now() - 29 * 86400000), new Date()]
  }
]

function params () {
  return { start: range.value?.[0], end: range.value?.[1] }
}

async function loadOutput () {
  const res = await reportApi.output({ ...params(), groupBy: groupBy.value })
  output.value = res.data || {}
  const rows = output.value.rows || []
  outputChart.render({
    color: ['#1f6feb', '#00b96b', '#f5222d'],
    tooltip: { trigger: 'axis' },
    legend: { data: ['报工总量', '良品', '不良'] },
    grid: { left: 50, right: 20, top: 40, bottom: 60 },
    xAxis: {
      type: 'category',
      data: rows.map((item) => item.name),
      axisLabel: { rotate: rows.length > 10 ? 40 : 0 }
    },
    yAxis: { type: 'value' },
    series: [
      { name: '报工总量', type: 'bar', barWidth: 18, data: rows.map((item) => item.total) },
      { name: '良品', type: 'bar', barWidth: 18, data: rows.map((item) => item.good) },
      { name: '不良', type: 'bar', barWidth: 18, data: rows.map((item) => item.bad) }
    ]
  })
}

async function loadQuality () {
  const res = await reportApi.quality(params())
  quality.value = res.data || {}
  const rows = quality.value.defectTypes || []
  qualityChart.render({
    color: ['#f5222d', '#faad14', '#1f6feb', '#722ed1', '#13c2c2', '#eb2f96'],
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [
      {
        type: 'pie',
        radius: ['40%', '66%'],
        label: { formatter: '{b}\n{c}' },
        data: rows.map((item) => ({ name: item.name, value: item.qty }))
      }
    ]
  })
}

async function loadDevice () {
  const res = await reportApi.device(params())
  deviceRows.value = res.data || []
}

async function loadStockValue () {
  const res = await reportApi.stockValue()
  stockValue.value = res.data || {}
}

async function loadAll () {
  await Promise.all([loadOutput(), loadQuality(), loadDevice(), loadStockValue()])
}

watch(tab, (value) => {
  if (value === 'quality') loadQuality()
})

onMounted(loadAll)

onUnmounted(() => {
  outputChart.dispose()
  qualityChart.dispose()
})
</script>
